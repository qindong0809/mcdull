package io.gitee.dqcer.mcdull.system.starter.scheduler;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.framework.spi.datasource.SchedulerRoutingDecision;
import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceCipher;
import io.gitee.dqcer.mcdull.system.api.service.PlatformDatasourceApi;
import io.gitee.dqcer.mcdull.system.api.vo.RemotePlatformDataSourceInfoVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SchedulerDataSourceFeignResolverTest {

    private PlatformDatasourceApi platformDatasourceApi;
    private DataSourceCipher dataSourceCipher;
    private SchedulerDataSourceFeignResolver resolver;

    @BeforeEach
    void setUp() {
        platformDatasourceApi = mock(PlatformDatasourceApi.class);
        dataSourceCipher = mock(DataSourceCipher.class);
        resolver = new SchedulerDataSourceFeignResolver(platformDatasourceApi, dataSourceCipher);
    }

    @Test
    void decryptsAndReturnsDescriptor() {
        RemotePlatformDataSourceInfoVO vo = descriptor();
        when(platformDatasourceApi.getPlatformDatasource()).thenReturn(InnerResult.success(vo));
        when(dataSourceCipher.decrypt("v1:ENC")).thenReturn("secret");

        SchedulerRoutingDecision decision = resolver.resolve("platform-scheduler");

        assertEquals("platform-scheduler", decision.code());
        assertEquals("PLATFORM", decision.scope());
        assertEquals("jdbc:mysql://localhost:3306/mcdull-cloud-3", decision.url());
        assertEquals("scheduler", decision.username());
        assertEquals("secret", decision.password());
        assertEquals("com.mysql.cj.jdbc.Driver", decision.driverClassName());
    }

    @Test
    void apiFailureFailsFast() {
        when(platformDatasourceApi.getPlatformDatasource())
                .thenReturn(InnerResult.<RemotePlatformDataSourceInfoVO>hystrixFallBack());

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> resolver.resolve("platform-scheduler"));
        assertTrue(ex.getMessage().contains("failed to fetch platform datasource"));
        assertTrue(ex.getMessage().contains("hystrix fall back"));
    }

    @Test
    void incompleteDescriptorFailsFast() {
        RemotePlatformDataSourceInfoVO vo = descriptor();
        vo.setUrl("");
        when(platformDatasourceApi.getPlatformDatasource()).thenReturn(InnerResult.success(vo));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> resolver.resolve("platform-scheduler"));
        assertTrue(ex.getMessage().contains("incomplete"));
    }

    @Test
    void wrongScopeFailsFast() {
        RemotePlatformDataSourceInfoVO vo = descriptor();
        vo.setScope("TENANT");
        when(platformDatasourceApi.getPlatformDatasource()).thenReturn(InnerResult.success(vo));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> resolver.resolve("platform-scheduler"));
        assertTrue(ex.getMessage().contains("unexpected"));
    }

    private RemotePlatformDataSourceInfoVO descriptor() {
        RemotePlatformDataSourceInfoVO vo = new RemotePlatformDataSourceInfoVO();
        vo.setCode("platform-scheduler");
        vo.setScope("PLATFORM");
        vo.setUrl("jdbc:mysql://localhost:3306/mcdull-cloud-3");
        vo.setUsername("scheduler");
        vo.setPassword("v1:ENC");
        vo.setDriverClassName("com.mysql.cj.jdbc.Driver");
        return vo;
    }
}
