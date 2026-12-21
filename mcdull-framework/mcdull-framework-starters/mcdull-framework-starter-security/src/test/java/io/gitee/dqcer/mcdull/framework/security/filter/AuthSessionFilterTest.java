package io.gitee.dqcer.mcdull.framework.security.filter;

import io.gitee.dqcer.mcdull.framework.security.config.GatewayProperties;
import io.gitee.dqcer.mcdull.framework.security.config.SecurityProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 校验"哪些路径必须持有 Same-Token"的判定，重点覆盖 P0-3：
 * {@code /inner/**} 不再被无条件放行。
 */
class AuthSessionFilterTest {

    private GatewayProperties gatewayProperties;
    private SecurityProperties securityProperties;
    private AuthSessionFilter filter;

    @BeforeEach
    void setUp() {
        gatewayProperties = new GatewayProperties();
        securityProperties = new SecurityProperties();
        // 三个判定方法都不使用 advice，构造时传 null 即可
        filter = new AuthSessionFilter(gatewayProperties, securityProperties, null);
    }

    @Test
    void innerApiRequiresSameToken() {
        assertTrue(filter.shouldCheckSameToken("/inner/system/user/1"),
                "/inner 必须校验 Same-Token，不能仅靠网络隔离");
        assertTrue(filter.shouldCheckSameToken("/inner/workflow/v1/approval/submit"));
    }

    @Test
    void businessApiRequiresSameToken() {
        assertTrue(filter.shouldCheckSameToken("/platform/user/list"));
    }

    @Test
    void infrastructurePathsAreExemptFromSameToken() {
        assertFalse(filter.shouldCheckSameToken("/actuator/health"));
        assertFalse(filter.shouldCheckSameToken("/error"));
        assertFalse(filter.shouldCheckSameToken("/v3/api-docs"));
    }

    @Test
    void druidConsoleIsNotExemptByDefault() {
        assertTrue(filter.shouldCheckSameToken("/druid/index.html"),
                "控制台不再硬编码放行，需由 mcdull.security.permit-paths 显式声明");
        assertFalse(filter.shouldSkipAuth("/druid/index.html"));
    }

    @Test
    void permitPathsBypassBothChecks() {
        securityProperties.setPermitPaths(List.of("/druid/**"));
        assertFalse(filter.shouldCheckSameToken("/druid/index.html"));
        assertTrue(filter.shouldSkipAuth("/druid/index.html"));
        // 其它路径不受影响
        assertTrue(filter.shouldCheckSameToken("/inner/system/user/1"));
    }

    @Test
    void noAuthPathsBypassBothChecks() {
        gatewayProperties.setNoAuth(List.of("/platform/auth/login"));
        assertFalse(filter.shouldCheckSameToken("/platform/auth/login"),
                "免鉴权配置应同时跳过 Same-Token 校验，避免两处白名单判定漂移");
        assertTrue(filter.shouldSkipAuth("/platform/auth/login"));
        assertTrue(filter.shouldCheckSameToken("/platform/user/list"), "其它路径不受影响");
    }

    @Test
    void innerApiSkipsLoginButNotSameToken() {
        assertTrue(filter.shouldSkipAuth("/inner/system/user/1"), "内部接口没有用户会话，跳过登录态校验");
        assertTrue(filter.shouldCheckSameToken("/inner/system/user/1"), "但仍必须有内部信任凭证");
    }

    @Test
    void hmacTokenPathsSkipLoginButStillRequireSameToken() {
        for (String path : List.of("/file/preview/inline", "/file/unzip/entry/content", "/file/unzip/export")) {
            assertTrue(filter.shouldSkipAuth(path), "HMAC 令牌地址不能要求登录态");
            assertTrue(filter.shouldCheckSameToken(path), "仍需校验网关下发的 Same-Token");
        }
    }

    @Test
    void switchOffDisablesSameTokenCheck() {
        gatewayProperties.setSameTokenEnabled(false);
        assertFalse(filter.shouldCheckSameToken("/inner/system/user/1"));
    }
}
