package io.gitee.dqcer.mcdull.framework.mysql.service;

import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.mysql.Database;
import io.gitee.dqcer.mcdull.framework.mysql.config.DataSourceBuilder;
import io.gitee.dqcer.mcdull.framework.mysql.config.DynamicContextHolder;
import io.gitee.dqcer.mcdull.framework.mysql.properties.DataSourceProperties;
import io.gitee.dqcer.mcdull.framework.mysql.routing.SwitchableDataSource;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantDataSourceResolver;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantRoutingDecision;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;
import java.util.function.IntConsumer;

/**
 * 租户批量任务执行器：后台任务场景下受控切库的统一入口。
 *
 * <p>请求侧的唯一切库点是 {@code DynamicDatasourceInterceptor}；本执行器是后台任务侧的唯一入口，
 * 负责租户数据源解析、池注册、上下文压栈/出栈与单租户异常隔离。
 * 业务只提供"在某个租户库里做什么"（{@link IntConsumer}），不接触切库细节。</p>
 *
 * <p>框架层不认识租户列表来源与应用编码语义：调用方负责传入 tenantId 列表并自行过滤。</p>
 *
 * @author dqcer
 */
public class TenantTaskExecutor {

    private static final Logger log = LoggerFactory.getLogger(TenantTaskExecutor.class);

    private final ObjectProvider<TenantDataSourceResolver> resolverProvider;

    private final SwitchableDataSource switchableDataSource;

    private final DataSourceProperties dataSourceProperties;

    public TenantTaskExecutor(ObjectProvider<TenantDataSourceResolver> resolverProvider,
                              SwitchableDataSource switchableDataSource,
                              DataSourceProperties dataSourceProperties) {
        this.resolverProvider = resolverProvider;
        this.switchableDataSource = switchableDataSource;
        this.dataSourceProperties = dataSourceProperties;
    }

    /**
     * 在每个租户库上下文中执行一次 action，单租户失败不影响其余租户。
     *
     * @param tenantIds 租户 ID 列表（由调用方过滤后传入）
     * @param action    在租户库上下文中执行的动作，入参为 tenantId
     * @return 成功/失败汇总
     */
    public TenantTaskResult execute(List<Integer> tenantIds, IntConsumer action) {
        TenantDataSourceResolver resolver = resolverProvider.orderedStream().findFirst()
                .orElse(TenantDataSourceResolver.NOOP);
        if (!resolver.enabled()) {
            LogHelp.info(log, "tenant task skipped: tenant routing disabled");
            return new TenantTaskResult(0, 0);
        }
        if (tenantIds == null || tenantIds.isEmpty()) {
            return new TenantTaskResult(0, 0);
        }

        int succeeded = 0;
        int failed = 0;
        for (Integer tenantId : tenantIds) {
            if (this.runOne(resolver, tenantId, action)) {
                succeeded++;
            } else {
                failed++;
            }
        }
        return new TenantTaskResult(succeeded, failed);
    }

    private boolean runOne(TenantDataSourceResolver resolver, Integer tenantId, IntConsumer action) {
        TenantRoutingDecision decision = resolver.resolveRouting("", tenantId, Boolean.TRUE);
        if (decision == null || !decision.authorized() || decision.dataSource() == null) {
            LogHelp.warn(log, "tenant task skipped, not authorized. tenantId={}", tenantId);
            return false;
        }

        TenantRoutingDecision.DataSource ds = decision.dataSource();
        ensureDataSource(ds);

        String pushedKey = null;
        try {
            DynamicContextHolder.push(ds.key());
            pushedKey = ds.key();
            action.accept(tenantId);
            return true;
        } catch (RuntimeException ex) {
            LogHelp.error(log, "tenant task failed. tenantId={}, cause={}", tenantId, ex.getMessage());
            return false;
        } finally {
            if (pushedKey != null) {
                String peek = DynamicContextHolder.peek();
                if (pushedKey.equals(peek)) {
                    DynamicContextHolder.poll();
                } else {
                    LogHelp.error(log, "tenant routing stack corrupted. expected={}, actual={}", pushedKey, peek);
                    DynamicContextHolder.clear();
                }
            }
        }
    }

    private void ensureDataSource(TenantRoutingDecision.DataSource ds) {
        if (switchableDataSource.containsDataSource(ds.key())) {
            return;
        }
        Database database = new Database();
        database.setUrl(ds.url());
        database.setUsername(ds.username());
        database.setPassword(ds.password());
        switchableDataSource.addDataSource(ds.key(), DataSourceBuilder.convertDruid(dataSourceProperties, database));
    }
}
