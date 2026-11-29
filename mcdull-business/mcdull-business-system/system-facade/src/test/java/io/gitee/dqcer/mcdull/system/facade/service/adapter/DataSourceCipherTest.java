package io.gitee.dqcer.mcdull.system.facade.service.adapter;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.facade.service.TenantDataSourceApi;
import io.gitee.dqcer.mcdull.system.facade.util.Base32Codec;
import io.gitee.dqcer.mcdull.system.facade.vo.RemoteDataSourceKeyVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DataSourceCipherTest {

    private static final String KEY = "1024abcd1024abcd1024abcd1024abcd";

    @Test
    void encryptThenDecrypt() {
        DataSourceCipher cipher = new DataSourceCipher(new LocalDataSourceKeyProvider(KEY, "v1"));
        cipher.init();

        String encrypted = cipher.encrypt("p@ssw0rd");

        assertNotEquals("p@ssw0rd", encrypted);
        assertTrue(encrypted.startsWith("v1:"));
        assertEquals("p@ssw0rd", cipher.decrypt(encrypted));
    }

    @Test
    void configuredVersionIsUsed() {
        DataSourceCipher cipher = new DataSourceCipher(new LocalDataSourceKeyProvider(KEY, "v2"));
        cipher.init();

        String encrypted = cipher.encrypt("p@ssw0rd");

        assertTrue(encrypted.startsWith("v2:"));
        assertEquals("p@ssw0rd", cipher.decrypt(encrypted));
    }

    @Test
    void legacyCipherWithoutVersionCanBeDecrypted() {
        DataSourceCipher cipher = new DataSourceCipher(new LocalDataSourceKeyProvider(KEY, "v1"));
        cipher.init();

        String versioned = cipher.encrypt("p@ssw0rd");
        String legacy = versioned.substring("v1:".length());

        assertEquals("p@ssw0rd", cipher.decrypt(legacy));
    }

    @Test
    void invalidKeyIsRejectedOnStartup() {
        DataSourceCipher cipher = new DataSourceCipher(new LocalDataSourceKeyProvider("short", "v1"));

        assertThrows(IllegalStateException.class, cipher::init);
    }

    @Test
    void missingLocalKeyIsRejectedOnStartup() {
        DataSourceCipher cipher = new DataSourceCipher(new LocalDataSourceKeyProvider(null, "v1"));

        IllegalStateException ex = assertThrows(IllegalStateException.class, cipher::init);
        assertTrue(ex.getMessage().contains("MCDULL_DATASOURCE_AES_KEY is missing"));
    }

    @Test
    void remoteKeyIsFetchedOnceAtStartup() {
        RemoteDataSourceKeyVO vo = new RemoteDataSourceKeyVO();
        vo.setKey(Base32Codec.encode(KEY.getBytes(StandardCharsets.UTF_8)));
        vo.setKeyVersion("v2");
        TenantDataSourceApi api = mock(TenantDataSourceApi.class);
        when(api.getDataSourceKey()).thenReturn(InnerResult.success(vo));
        ObjectProvider<TenantDataSourceApi> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(api);
        DataSourceCipher cipher = new DataSourceCipher(new RemoteDataSourceKeyProvider(provider));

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
        ObjectProvider<TenantDataSourceApi> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(api);
        DataSourceCipher cipher = new DataSourceCipher(new RemoteDataSourceKeyProvider(provider));

        assertThrows(IllegalStateException.class, cipher::init);
    }
}
