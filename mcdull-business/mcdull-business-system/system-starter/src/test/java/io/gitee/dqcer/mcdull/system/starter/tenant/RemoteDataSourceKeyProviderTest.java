package io.gitee.dqcer.mcdull.system.starter.tenant;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceCipher;
import io.gitee.dqcer.mcdull.system.api.service.TenantDataSourceApi;
import io.gitee.dqcer.mcdull.system.api.util.Base32Codec;
import io.gitee.dqcer.mcdull.system.api.vo.RemoteDataSourceKeyVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RemoteDataSourceKeyProviderTest {

    private static final String KEY = "1024abcd1024abcd1024abcd1024abcd";

    @Test
    void remoteKeyIsFetchedOnceAtStartup() {
        RemoteDataSourceKeyVO vo = new RemoteDataSourceKeyVO();
        vo.setKey(Base32Codec.encode(KEY.getBytes(StandardCharsets.UTF_8)));
        vo.setKeyVersion("v2");
        TenantDataSourceApi api = mock(TenantDataSourceApi.class);
        when(api.getDataSourceKey()).thenReturn(InnerResult.success(vo));
        DataSourceCipher cipher = new DataSourceCipher(new RemoteDataSourceKeyProvider(providerOf(api)));

        cipher.init();

        String encrypted = cipher.encrypt("p@ssw0rd");
        assertTrue(encrypted.startsWith("v2:"));
        assertEquals("p@ssw0rd", cipher.decrypt(encrypted));
        assertEquals("p@ssw0rd", cipher.decrypt(encrypted));
        verify(api, times(1)).getDataSourceKey();
    }

    @Test
    void remoteFetchFailureFailsFastOnStartup() {
        TenantDataSourceApi api = mock(TenantDataSourceApi.class);
        when(api.getDataSourceKey()).thenReturn(InnerResult.hystrixFallBack());
        DataSourceCipher cipher = new DataSourceCipher(new RemoteDataSourceKeyProvider(providerOf(api)));

        assertThrows(IllegalStateException.class, cipher::init);
    }

    @Test
    void missingFeignClientFailsFastOnStartup() {
        DataSourceCipher cipher = new DataSourceCipher(new RemoteDataSourceKeyProvider(providerOf(null)));

        IllegalStateException ex = assertThrows(IllegalStateException.class, cipher::init);
        assertTrue(ex.getMessage().contains("@EnableSystemFeignClients"));
    }

    @SuppressWarnings("unchecked")
    private ObjectProvider<TenantDataSourceApi> providerOf(TenantDataSourceApi api) {
        ObjectProvider<TenantDataSourceApi> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(api);
        return provider;
    }
}
