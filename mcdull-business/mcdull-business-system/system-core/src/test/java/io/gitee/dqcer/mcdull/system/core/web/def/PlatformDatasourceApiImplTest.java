package io.gitee.dqcer.mcdull.system.core.web.def;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceCipher;
import io.gitee.dqcer.mcdull.system.api.vo.RemotePlatformDataSourceInfoVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlatformDatasourceApiImplTest {

    private MockEnvironment environment;
    private DataSourceCipher dataSourceCipher;
    private PlatformDatasourceApiImpl api;

    @BeforeEach
    void setUp() {
        environment = new MockEnvironment();
        dataSourceCipher = mock(DataSourceCipher.class);
        api = new PlatformDatasourceApiImpl();
        ReflectionTestUtils.setField(api, "environment", environment);
        ReflectionTestUtils.setField(api, "dataSourceCipher", dataSourceCipher);
    }

    @Test
    void returnsEncryptedPlatformDescriptor() {
        environment.withProperty("spring.datasource.url", "jdbc:mysql://localhost:3306/mcdull-cloud-3");
        environment.withProperty("spring.datasource.username", "scheduler");
        environment.withProperty("spring.datasource.password", "secret");
        environment.withProperty("spring.datasource.driver-class-name", "com.mysql.cj.jdbc.Driver");
        when(dataSourceCipher.encrypt("secret")).thenReturn("v1:ENC");

        InnerResult<RemotePlatformDataSourceInfoVO> result = api.getPlatformDatasource();

        assertTrue(result.isOk());
        RemotePlatformDataSourceInfoVO vo = result.unwrap();
        assertEquals("platform-scheduler", vo.getCode());
        assertEquals("PLATFORM", vo.getScope());
        assertEquals("jdbc:mysql://localhost:3306/mcdull-cloud-3", vo.getUrl());
        assertEquals("scheduler", vo.getUsername());
        assertEquals("v1:ENC", vo.getPassword());
        assertEquals("com.mysql.cj.jdbc.Driver", vo.getDriverClassName());
    }

    @Test
    void missingConfigReturnsError() {
        environment.withProperty("spring.datasource.url", "jdbc:mysql://localhost:3306/mcdull-cloud-3");

        InnerResult<RemotePlatformDataSourceInfoVO> result = api.getPlatformDatasource();

        assertFalse(result.isOk());
    }
}
