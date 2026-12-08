package io.gitee.dqcer.mcdull.framework.security.filter;

import cn.dev33.satoken.exception.SaTokenException;
import cn.dev33.satoken.same.SaSameUtil;
import cn.hutool.core.collection.CollUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.base.storage.CacheUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.IMutableUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.framework.security.StpKit;
import io.gitee.dqcer.mcdull.framework.security.advice.SaTokenExceptionAdvice;
import io.gitee.dqcer.mcdull.framework.security.config.GatewayProperties;
import io.gitee.dqcer.mcdull.framework.security.config.SecurityProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Same-Token 校验与登录态解析。
 * <p>
 * 先校验网关下发的 Same-Token，确认请求来自网关或可信内部调用；再按请求路径选择对应的
 * sa-token 账号体系，把会话里的用户信息并入 {@link UnifySession}；未登录时由
 * {@link StpKit} 抛出 {@code SaTokenException} 并在此渲染 401 响应体。
 * <p>
 * 必须排在 {@code HttpTraceLogFilter}（order=2）之后：它要往后者建好的 {@link UnifySession} 上并字段。
 *
 * @author dqcer
 * @since 2026-11-19
 */
public class AuthSessionFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(AuthSessionFilter.class);
    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * 不需要登录态的路径。
     * <p>注意 {@code /druid/**} 不在此列：基础设施面板是否放行由
     * {@code mcdull.security.permit-paths} 在具体环境显式声明。
     */
    private static final String[] EXCLUDE_PATTERNS = {
        GlobalConstant.LOGIN_URL + GlobalConstant.ALL_PATTERNS,
        GlobalConstant.INNER_API + GlobalConstant.ALL_PATTERNS,
        GlobalConstant.FAVICON_ICO,
        GlobalConstant.ACTUATOR_ALL,
        "/monitoring" + GlobalConstant.ALL_PATTERNS,
        "/upload" + GlobalConstant.ALL_PATTERNS,
        "/error",
        "/home/upload" + GlobalConstant.ALL_PATTERNS,
        "/mp3" + GlobalConstant.ALL_PATTERNS,
    };

    /**
     * 不需要校验 Same-Token 的路径。
     * <p>{@code /inner/**} <b>不</b>在此列：内部接口虽然不经过网关、没有网关下发的 Same-Token，
     * 但调用方会通过 {@code mcdull-framework-spi} 的 {@code InternalCredentialProvider} 取到同一枚
     * Same-Token，由传输层（starter-feign 的 {@code InternalCredentialInterceptor}，且仅限
     * {@code /inner} 路径）自动注入。这样"网络可达即可调用内部接口"就收敛为"必须持有内部信任凭证"。
     */
    private static final String[] SAME_TOKEN_EXCLUDE_PATTERNS = {
        GlobalConstant.IGNORE_URL + GlobalConstant.ALL_PATTERNS,
        GlobalConstant.ACTUATOR_ALL,
        GlobalConstant.FAVICON_ICO,
        "/error",
        "/monitoring" + GlobalConstant.ALL_PATTERNS,
        "/upload" + GlobalConstant.ALL_PATTERNS,
        "/home/upload" + GlobalConstant.ALL_PATTERNS,
        "/mp3" + GlobalConstant.ALL_PATTERNS,
        "/doc.html/**",
        "/doc-ui.html/**",
        "/doc-resources/**",
        "/webjars/**",
        "/v3/api-docs/**",
        "/v3/def-docs/**",
    };

    /**
     * 后台管理业务接口仍使用业务端登录态，按默认会话读取用户上下文；
     * 仅 /administrator/auth/** 等认证接口使用 ADMIN 会话。
     */
    private static final String[] ADMIN_MANAGEMENT_DEFAULT_SESSION_PATTERNS = {
        GlobalConstant.ADMINISTRATOR_PATH + "/system/**",
        GlobalConstant.ADMINISTRATOR_PATH + "/tenant/**",
        GlobalConstant.ADMINISTRATOR_PATH + "/datasource/**",
        GlobalConstant.ADMINISTRATOR_PATH + "/i18n/**",
    };

    private final GatewayProperties gatewayProperties;
    private final SecurityProperties securityProperties;
    private final SaTokenExceptionAdvice saTokenExceptionAdvice;

    public AuthSessionFilter(GatewayProperties gatewayProperties,
                             SecurityProperties securityProperties,
                             SaTokenExceptionAdvice saTokenExceptionAdvice) {
        this.gatewayProperties = gatewayProperties;
        this.securityProperties = securityProperties;
        this.saTokenExceptionAdvice = saTokenExceptionAdvice;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // 如果是OPTIONS预检请求，直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }
        String requestUrl = request.getRequestURI();
        try {
            if (this.shouldCheckSameToken(requestUrl)) {
                SaSameUtil.checkToken(request.getHeader(SaSameUtil.SAME_TOKEN));
            }
            if (this.shouldSkipAuth(requestUrl)) {
                LogHelp.debug(log, "Should skip auth. url：{}", requestUrl);
                UserContextHolder.setDefaultSession();
                filterChain.doFilter(request, response);
                return;
            }
            CacheUserSession cacheUser = this.validateAndGetUser(requestUrl);
            IMutableUserSession unifySession = UserContextHolder.writable();
            if (unifySession != null) {
                unifySession.copyCommon(cacheUser);
            }
            filterChain.doFilter(request, response);
        } catch (SaTokenException exception) {
            this.errorResult(response, exception);
        }
    }

    private CacheUserSession validateAndGetUser(String requestUrl) {
        if (Arrays.stream(ADMIN_MANAGEMENT_DEFAULT_SESSION_PATTERNS)
                .anyMatch(pattern -> PATH_MATCHER.match(pattern, requestUrl))) {
            return StpKit.DEFAULT.getSession().get(GlobalConstant.CACHE_CURRENT_USER, new CacheUserSession());
        }
        if (PATH_MATCHER.match(GlobalConstant.ADMINISTRATOR_PATH + GlobalConstant.ALL_PATTERNS, requestUrl)) {
            return StpKit.ADMIN.getSession().get(GlobalConstant.CACHE_CURRENT_ADMINISTRATOR_USER, new CacheUserSession());
        }
        if (PATH_MATCHER.match(GlobalConstant.APP_PATH + GlobalConstant.ALL_PATTERNS, requestUrl)) {
            return StpKit.APP_USER.getSession().get(GlobalConstant.CACHE_CURRENT_APP_USER, new CacheUserSession());
        }
        return StpKit.DEFAULT.getSession().get(GlobalConstant.CACHE_CURRENT_USER, new CacheUserSession());
    }

    /**
     * 是否需要校验 Same-Token。
     * <p>包内可见，便于单测直接覆盖"哪些路径必须持有内部凭证"。
     *
     * @param path 请求路径
     * @return true 表示必须校验
     */
    boolean shouldCheckSameToken(String path) {
        if (!gatewayProperties.isSameTokenEnabled()) {
            return false;
        }
        if (this.matchesPermitPath(path)) {
            return false;
        }
        return Arrays.stream(SAME_TOKEN_EXCLUDE_PATTERNS)
                .noneMatch(pattern -> PATH_MATCHER.match(pattern, path));
    }

    public boolean shouldSkipAuth(String path) {
        if (this.matchesPermitPath(path)) {
            return true;
        }
        List<String> allNoAuthList = new ArrayList<>();
        List<String> noAuthList = gatewayProperties.getNoAuth();
        if (CollUtil.isNotEmpty(noAuthList)) {
            allNoAuthList.addAll(noAuthList);
        }
        allNoAuthList.addAll(Arrays.asList(EXCLUDE_PATTERNS));
        allNoAuthList.add(GlobalConstant.IGNORE_URL + GlobalConstant.ALL_PATTERNS);
        return allNoAuthList.stream().anyMatch(url -> PATH_MATCHER.match(url, path));
    }

    private boolean matchesPermitPath(String path) {
        List<String> permitPaths = securityProperties == null ? null : securityProperties.getPermitPaths();
        return CollUtil.isNotEmpty(permitPaths)
                && permitPaths.stream().anyMatch(pattern -> PATH_MATCHER.match(pattern, path));
    }

    private void errorResult(HttpServletResponse response, SaTokenException exception) {
        var result = saTokenExceptionAdvice.toResult(exception);
        try (OutputStream out = response.getOutputStream()) {
            // CORS响应头由高优先级的CorsFilter统一处理，此处不再手工设置（手工设置*且缺少凭证头会被浏览器拦截）
            response.setHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
            OBJECT_MAPPER.writeValue(out, result);
            out.flush();
        } catch (IOException e) {
            // 401 响应写入失败时客户端多半已断开，再抛异常只会污染过滤器链
            LogHelp.error(log, "Write error response failed.", e);
        }
    }
}
