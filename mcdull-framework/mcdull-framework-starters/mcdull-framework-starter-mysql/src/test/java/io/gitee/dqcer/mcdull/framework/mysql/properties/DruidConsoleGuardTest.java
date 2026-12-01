package io.gitee.dqcer.mcdull.framework.mysql.properties;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Druid 控制台守卫：默认关闭、开启必须有密码与来源白名单、生产需显式放行。
 */
class DruidConsoleGuardTest {

    @Test
    void disabledConsolePassesEvenInProd() {
        DruidConsoleProperties properties = new DruidConsoleProperties();
        assertFalse(properties.isEnabled(), "默认必须关闭");
        assertDoesNotThrow(() -> DruidConsoleGuard.validate(properties, "prod"));
    }

    @Test
    void enabledConsoleRequiresPassword() {
        DruidConsoleProperties properties = enabled();
        properties.setLoginPassword(null);
        assertThrows(IllegalStateException.class, () -> DruidConsoleGuard.validate(properties, "local"));
    }

    @Test
    void enabledConsoleRequiresExplicitAllowList() {
        DruidConsoleProperties properties = enabled();
        properties.setAllow("");
        assertThrows(IllegalStateException.class, () -> DruidConsoleGuard.validate(properties, "local"));
    }

    @Test
    void enabledConsoleRejectsUnrestrictedAllow() {
        DruidConsoleProperties properties = enabled();
        for (String allow : new String[]{"*", "0.0.0.0/0", "::/0", "127.0.0.1, 0.0.0.0/0"}) {
            properties.setAllow(allow);
            assertThrows(IllegalStateException.class,
                    () -> DruidConsoleGuard.validate(properties, "local"), "allow=" + allow + " 必须被拒绝");
        }
    }

    @Test
    void enabledConsoleAcceptsExplicitAllowList() {
        DruidConsoleProperties properties = enabled();
        properties.setAllow("127.0.0.1, 10.0.0.8");
        assertDoesNotThrow(() -> DruidConsoleGuard.validate(properties, "local"));
    }

    @Test
    void enabledConsoleIsRejectedInProdByDefault() {
        DruidConsoleProperties properties = enabled();
        assertThrows(IllegalStateException.class, () -> DruidConsoleGuard.validate(properties, "prod"));
    }

    @Test
    void enabledConsoleAllowedInProdOnlyWhenConfirmed() {
        DruidConsoleProperties properties = enabled();
        properties.setAllowInProd(true);
        assertDoesNotThrow(() -> DruidConsoleGuard.validate(properties, "prod"));
    }

    @Test
    void enabledConsoleAllowedInLocal() {
        DruidConsoleProperties properties = enabled();
        assertDoesNotThrow(() -> DruidConsoleGuard.validate(properties, "local"));
        assertDoesNotThrow(() -> DruidConsoleGuard.validate(properties, "test"));
    }

    @Test
    void defaultAllowIsLoopbackOnly() {
        assertEqualsLoopback(new DruidConsoleProperties().getAllow());
    }

    @Test
    void isProdMatchesKnownProfiles() {
        assertTrue(DruidConsoleGuard.isProd("prod"));
        assertTrue(DruidConsoleGuard.isProd("local", "PRODUCTION"));
        assertTrue(DruidConsoleGuard.isProd("prod-cn"), "自定义生产 profile 必须被识别");
        assertTrue(DruidConsoleGuard.isProd("prod-shanghai"));
        assertFalse(DruidConsoleGuard.isProd("local"));
        assertFalse(DruidConsoleGuard.isProd("local", "testing"));
        assertFalse(DruidConsoleGuard.isProd((String[]) null));
    }

    private DruidConsoleProperties enabled() {
        DruidConsoleProperties properties = new DruidConsoleProperties();
        properties.setEnabled(true);
        properties.setLoginPassword("secret");
        return properties;
    }

    private void assertEqualsLoopback(String allow) {
        assertTrue("127.0.0.1".equals(allow), "默认来源必须限制为本机");
    }
}
