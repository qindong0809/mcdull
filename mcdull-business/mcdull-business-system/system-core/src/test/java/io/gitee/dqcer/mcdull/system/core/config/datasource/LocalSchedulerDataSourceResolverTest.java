package io.gitee.dqcer.mcdull.system.core.config.datasource;

import io.gitee.dqcer.mcdull.framework.spi.datasource.SchedulerRoutingDecision;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalSchedulerDataSourceResolverTest {

    @Test
    void resolvesPlatformSchedulerDescriptor() {
        MockEnvironment environment = new MockEnvironment();
        environment.withProperty("spring.datasource.url", "jdbc:mysql://localhost:3306/mcdull-cloud-3");
        environment.withProperty("spring.datasource.username", "scheduler");
        environment.withProperty("spring.datasource.password", "secret");
        environment.withProperty("spring.datasource.driver-class-name", "com.mysql.cj.jdbc.Driver");

        SchedulerRoutingDecision decision =
                new LocalSchedulerDataSourceResolver(environment).resolve("platform-scheduler");

        assertEquals("platform-scheduler", decision.code());
        assertEquals("PLATFORM", decision.scope());
        assertEquals("jdbc:mysql://localhost:3306/mcdull-cloud-3", decision.url());
        assertEquals("scheduler", decision.username());
        assertEquals("secret", decision.password());
        assertEquals("com.mysql.cj.jdbc.Driver", decision.driverClassName());
    }

    @Test
    void rejectsUnsupportedCode() {
        MockEnvironment environment = new MockEnvironment();

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> new LocalSchedulerDataSourceResolver(environment).resolve("tenant-1"));
        assertTrue(ex.getMessage().contains("unsupported"));
    }

    @Test
    void failsWhenPlatformDatasourceMissing() {
        MockEnvironment environment = new MockEnvironment();
        environment.withProperty("spring.datasource.url", "jdbc:mysql://localhost:3306/mcdull-cloud-3");

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> new LocalSchedulerDataSourceResolver(environment).resolve("platform-scheduler"));
        assertTrue(ex.getMessage().contains("platform datasource"));
    }
}
