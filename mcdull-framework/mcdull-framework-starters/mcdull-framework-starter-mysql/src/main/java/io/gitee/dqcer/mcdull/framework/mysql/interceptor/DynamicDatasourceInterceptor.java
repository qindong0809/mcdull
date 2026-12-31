package io.gitee.dqcer.mcdull.framework.mysql.interceptor;

import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.constants.HttpHeaderConstants;
import io.gitee.dqcer.mcdull.framework.base.exception.TenantRoutingException;
import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.base.storage.IUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantContext;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantIsolationMode;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.framework.base.wrapper.TenantCode;
import io.gitee.dqcer.mcdull.framework.mysql.Database;
import io.gitee.dqcer.mcdull.framework.mysql.config.DataSourceBuilder;
import io.gitee.dqcer.mcdull.framework.mysql.config.DynamicContextHolder;
import io.gitee.dqcer.mcdull.framework.mysql.config.RoutingDataSource;
import io.gitee.dqcer.mcdull.framework.mysql.properties.DataSourceProperties;
import io.gitee.dqcer.mcdull.framework.mysql.properties.TenantRoutingMode;
import io.gitee.dqcer.mcdull.framework.mysql.properties.TenantRoutingProperties;
import io.gitee.dqcer.mcdull.framework.mysql.routing.SwitchableDataSource;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantDataSourceResolver;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantRoutingDecision;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 租户数据源拦截器：仅按 tenantId 切库的唯一切库点。
 * <p>
 * 决策顺序：
 * <ol>
 *     <li>OFF / METADATA 模式沿用原行为；</li>
 *     <li>TENANT 模式禁止 master 兜底，必须先解析出完整租户数据源；</li>
 *     <li>取请求头 tid；空或非法 -> 403；</li>
 *     <li>经 SPI 一次完成用户授权判断与数据源解析，任何失败都 fail-closed；</li>
 *     <li>注册物理池并入栈，按严格 LIFO 出栈。</li>
 * </ol>
 * 身份只取服务端会话，请求头 uid 不可信、tid 仅表示用户当前选择。
 *
 * @author dqcer
 * @since 2022/01/11
 */
public class DynamicDatasourceInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(DynamicDatasourceInterceptor.class);

    private static final String ATTR_TENANT_KEY = DynamicDatasourceInterceptor.class.getName() + ".TENANT_KEY";
    private static final String ATTR_ROUTING_MODE = DynamicDatasourceInterceptor.class.getName() + ".ROUTING_MODE";

    private final SwitchableDataSource switchableDataSource;
    private final DataSourceProperties properties;
    private final TenantRoutingProperties routingProperties;
    private final ObjectProvider<TenantDataSourceResolver> resolverProvider;

    public DynamicDatasourceInterceptor(SwitchableDataSource switchableDataSource,
                                        DataSourceProperties properties,
                                        TenantRoutingProperties routingProperties,
                                        ObjectProvider<TenantDataSourceResolver> resolverProvider) {
        this.switchableDataSource = switchableDataSource;
        this.properties = properties;
        this.routingProperties = routingProperties;
        this.resolverProvider = resolverProvider;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String url = request.getRequestURL().toString();
        TenantDataSourceResolver resolver = resolverProvider.orderedStream().findFirst()
                .orElse(TenantDataSourceResolver.NOOP);
        TenantRoutingMode mode = resolveMode(resolver);
        request.setAttribute(ATTR_ROUTING_MODE, mode);
        // 默认池绑定收敛到此处：请求侧唯一入口，避免 Filter 在鉴权前就切库
        switchableDataSource.switchDataSource();

        // ① 非租户应用 / 元数据服务：保持原行为
        if (mode == TenantRoutingMode.OFF || mode == TenantRoutingMode.METADATA) {
            return true;
        }

        // ② TENANT 模式必须有真实 resolver
        if (!resolver.enabled()) {
            throw new TenantRoutingException(TenantCode.DS_INVALID);
        }

        // ③ TENANT 模式禁止把 master 当路由兜底
        if (routingProperties.isMasterGuard() && !isBlank(properties.getUrl())) {
            LogHelp.error(log, "TENANT 模式禁止配置本地 master 数据源，拒绝请求。 url={}", url);
            throw new TenantRoutingException(TenantCode.DS_INVALID);
        }

        // ④ 取租户 ID：常规请求来自用户当前选择；内部可信通道来自 Same-Token 认证后的透传 tid
        Integer tenantId = parseTenantId(request.getHeader(HttpHeaderConstants.T_ID));
        boolean internalTrusted = isTrustedInternalCall(request);

        // ⑤ 一次完成授权校验与数据源解析
        //    内部可信通道无用户登录态，走无用户授权的单租户解析；常规请求仍强制用户-租户授权
        TenantRoutingDecision decision;
        if (internalTrusted) {
            decision = resolver.resolveForInternal(tenantId);
            if (decision == null || !decision.authorized()) {
                LogHelp.error(log, "内部通道租户数据源解析失败. tid={}，请求url={}", tenantId, url);
                throw new TenantRoutingException(TenantCode.TENANT_FORBIDDEN);
            }
        } else {
            IUserSession session = UserContextHolder.current();
            if (session == null || session.getUserId() == null) {
                throw new TenantRoutingException(TenantCode.TENANT_FORBIDDEN);
            }
            decision = resolver.resolveRouting(
                    session.getUserId(), tenantId, session.getAdministratorFlag());
            if (decision == null || !decision.authorized()) {
                LogHelp.error(log, "租户越权访问. userId={}, tid={}，请求url={}", session.getUserId(), tenantId, url);
                throw new TenantRoutingException(TenantCode.TENANT_FORBIDDEN);
            }
        }

        // ⑥ 解析结果校验：失败必须抛异常，禁止 null / 半截对象
        TenantRoutingDecision.DataSource dataSource = decision.dataSource();
        validateDataSource(dataSource, tenantId, decision.isolationMode());

        // ⑦ 数据源数量上限
        if (!switchableDataSource.containsDataSource(dataSource.key())
                && switchableDataSource.dataSourceCount() >= RoutingDataSource.MAX_DATASOURCE_COUNT) {
            LogHelp.error(log, "数据源数量超过上限 {}，拒绝注册 key={}, url={}", RoutingDataSource.MAX_DATASOURCE_COUNT, dataSource.key(), url);
            throw new TenantRoutingException(TenantCode.DS_LIMIT);
        }

        // ⑧ 注册物理池并入栈
        registerIfAbsent(dataSource);
        DynamicContextHolder.push(dataSource.key());
        request.setAttribute(ATTR_TENANT_KEY, dataSource.key());

        // ⑨ 严格断言：栈顶必须是租户 key，不能是 master
        if (!dataSource.key().equals(DynamicContextHolder.peek())) {
            throw new TenantRoutingException(TenantCode.ROUTING_VIOLATION);
        }

        // ⑩ 绑定租户上下文：切库与行级注入的唯一事实源，与授权通过后的 tid 同源
        TenantContext.bind(String.valueOf(tenantId), TenantIsolationMode.ofCode(decision.isolationMode()));

        LogHelp.debug(log, "租户 {} 绑定数据源 {}，当前路由 {}，请求url={}", tenantId, dataSource.key(), DynamicContextHolder.peek(), url);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        Object modeAttr = request.getAttribute(ATTR_ROUTING_MODE);
        if (!(modeAttr instanceof TenantRoutingMode mode)) {
            return;
        }
        request.removeAttribute(ATTR_ROUTING_MODE);
        // 无论哪种模式均清理租户上下文，避免请求线程残留污染后续请求
        TenantContext.clear();
        if (mode == TenantRoutingMode.OFF || mode == TenantRoutingMode.METADATA) {
            switchableDataSource.removeDataSource();
            return;
        }
        Object key = request.getAttribute(ATTR_TENANT_KEY);
        if (!(key instanceof String expectedKey)) {
            return;
        }
        String current = DynamicContextHolder.peek();
        if (!expectedKey.equals(current)) {
            LogHelp.error(log, "租户数据源上下文错乱. expected={}, actual={}", expectedKey, current);
            DynamicContextHolder.clear();
        } else {
            DynamicContextHolder.poll();
        }
        request.removeAttribute(ATTR_TENANT_KEY);
    }

    /**
     * 内部可信通道判定：必须同时满足 Same-Token 校验通过标记与 /inner/** 路径。
     * 仅凭路径不足以采信透传的 tid，避免放行白名单误配时形成授权旁路。
     */
    private boolean isTrustedInternalCall(HttpServletRequest request) {
        return Boolean.TRUE.equals(request.getAttribute(GlobalConstant.INTERNAL_TRUSTED_ATTR))
                && request.getRequestURI().startsWith(GlobalConstant.INNER_API + "/");
    }

    private TenantRoutingMode resolveMode(TenantDataSourceResolver resolver) {
        if (routingProperties.getMode() != null) {
            return routingProperties.getMode();
        }
        return resolver.enabled() ? TenantRoutingMode.TENANT : TenantRoutingMode.OFF;
    }

    private Integer parseTenantId(String headerTenant) {
        if (isBlank(headerTenant)) {
            throw new TenantRoutingException(TenantCode.TENANT_FORBIDDEN);
        }
        try {
            int tenantId = Integer.parseInt(headerTenant.trim());
            if (tenantId <= 0) {
                throw new TenantRoutingException(TenantCode.TENANT_FORBIDDEN);
            }
            return tenantId;
        } catch (NumberFormatException ex) {
            throw new TenantRoutingException(TenantCode.TENANT_FORBIDDEN, ex);
        }
    }

    private void validateDataSource(TenantRoutingDecision.DataSource ds, Integer tenantId, Integer isolationMode) {
        if (ds == null
                || isBlank(ds.key())
                || isBlank(ds.url())
                || isBlank(ds.username())
                || isBlank(ds.password())) {
            throw new TenantRoutingException(TenantCode.DS_INVALID);
        }
        String expectedKey = TenantIsolationMode.ofCode(isolationMode) == TenantIsolationMode.ROW
                ? TenantRoutingDecision.ROW_SHARED_KEY
                : "tenant_" + tenantId;
        if (!tenantId.equals(ds.tenantId()) || !expectedKey.equals(ds.key())) {
            throw new TenantRoutingException(TenantCode.DS_INVALID);
        }
    }

    private void registerIfAbsent(TenantRoutingDecision.DataSource ds) {
        if (switchableDataSource.containsDataSource(ds.key())) {
            return;
        }
        Database database = new Database();
        database.setUrl(ds.url());
        database.setUsername(ds.username());
        database.setPassword(ds.password());
        switchableDataSource.addDataSource(ds.key(), DataSourceBuilder.convertDruid(properties, database));
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
