package io.gitee.dqcer.mcdull.framework.scheduler.config;

import io.gitee.dqcer.mcdull.framework.spi.datasource.SchedulerDataSourceResolver;
import io.gitee.dqcer.mcdull.framework.spi.datasource.SchedulerRoutingDecision;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.jdbc.DataSourceBuilder;

import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class SchedulerDataSourceProviderTest {

    @Test
    @SuppressWarnings("unchecked")
    void missingResolverFailsFast() {
        ObjectProvider<SchedulerDataSourceResolver> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(null);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> new SchedulerDataSourceProvider(new SchedulerProperties(), provider));
        assertTrue(ex.getMessage().contains("SchedulerDataSourceResolver"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void incompleteDescriptorFailsFast() {
        ObjectProvider<SchedulerDataSourceResolver> provider = mock(ObjectProvider.class);
        SchedulerDataSourceResolver resolver = mock(SchedulerDataSourceResolver.class);
        when(provider.getIfAvailable()).thenReturn(resolver);
        when(resolver.enabled()).thenReturn(true);
        when(resolver.resolve("platform-scheduler")).thenReturn(
                new SchedulerRoutingDecision("platform-scheduler", "PLATFORM", "", "", "", ""));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> new SchedulerDataSourceProvider(new SchedulerProperties(), provider));
        assertTrue(ex.getMessage().contains("调度库连接描述符不完整"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void buildsOwnDataSourceFromDescriptor() {
        ObjectProvider<SchedulerDataSourceResolver> provider = mock(ObjectProvider.class);
        SchedulerDataSourceResolver resolver = mock(SchedulerDataSourceResolver.class);
        when(provider.getIfAvailable()).thenReturn(resolver);
        when(resolver.enabled()).thenReturn(true);
        when(resolver.resolve("platform-scheduler")).thenReturn(new SchedulerRoutingDecision(
                "platform-scheduler", "PLATFORM",
                "jdbc:mysql://localhost:3306/mcdull-cloud-3", "scheduler", "secret",
                "com.mysql.cj.jdbc.Driver"));

        DataSource expected = mock(DataSource.class);
        DataSourceBuilder builder = mock(DataSourceBuilder.class);
        try (MockedStatic<DataSourceBuilder> mocked = mockStatic(DataSourceBuilder.class)) {
            mocked.when(DataSourceBuilder::create).thenReturn(builder);
            when(builder.url("jdbc:mysql://localhost:3306/mcdull-cloud-3")).thenReturn(builder);
            when(builder.username("scheduler")).thenReturn(builder);
            when(builder.password("secret")).thenReturn(builder);
            when(builder.driverClassName("com.mysql.cj.jdbc.Driver")).thenReturn(builder);
            when(builder.build()).thenReturn(expected);

            SchedulerDataSourceProvider result = new SchedulerDataSourceProvider(new SchedulerProperties(), provider);

            assertSame(expected, result.getDataSource());
        }
    }
}
