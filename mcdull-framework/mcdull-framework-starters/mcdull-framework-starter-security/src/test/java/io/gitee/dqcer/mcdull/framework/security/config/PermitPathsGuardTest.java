package io.gitee.dqcer.mcdull.framework.security.config;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * permit-paths 守卫：默认空放行；生产配置任何条目即阻断启动。
 */
class PermitPathsGuardTest {

    @Test
    void emptyPermitPathsPassesEvenInProd() {
        SecurityProperties properties = new SecurityProperties();
        assertTrue(properties.getPermitPaths().isEmpty(), "默认必须不放行任何路径");
        assertDoesNotThrow(() -> PermitPathsGuard.validate(properties, "prod"));
    }

    @Test
    void permitPathsRejectedInProd() {
        assertThrows(IllegalStateException.class,
                () -> PermitPathsGuard.validate(withPermitPath(), "prod"));
    }

    @Test
    void permitPathsAllowedInLocalAndTest() {
        SecurityProperties properties = withPermitPath();
        assertDoesNotThrow(() -> PermitPathsGuard.validate(properties, "local"));
        assertDoesNotThrow(() -> PermitPathsGuard.validate(properties, "test"));
    }

    @Test
    void nullPropertiesPasses() {
        assertDoesNotThrow(() -> PermitPathsGuard.validate(null, "prod"));
    }

    @Test
    void isProdMatchesCustomProdProfiles() {
        assertTrue(PermitPathsGuard.isProd("prod"));
        assertTrue(PermitPathsGuard.isProd("production"));
        assertTrue(PermitPathsGuard.isProd("PRODUCTION"));
        assertTrue(PermitPathsGuard.isProd("local", "prod-cn"));
        assertTrue(PermitPathsGuard.isProd("prod-shanghai"));
    }

    @Test
    void isProdRejectsNonProdProfiles() {
        assertFalse(PermitPathsGuard.isProd("local"));
        assertFalse(PermitPathsGuard.isProd("test"));
        assertFalse(PermitPathsGuard.isProd("local", "testing"));
        assertFalse(PermitPathsGuard.isProd((String[]) null));
        assertFalse(PermitPathsGuard.isProd());
    }

    private SecurityProperties withPermitPath() {
        SecurityProperties properties = new SecurityProperties();
        properties.setPermitPaths(List.of("/druid/**"));
        return properties;
    }
}
