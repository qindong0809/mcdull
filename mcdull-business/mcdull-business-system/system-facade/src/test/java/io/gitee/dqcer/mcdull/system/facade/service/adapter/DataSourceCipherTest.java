package io.gitee.dqcer.mcdull.system.facade.service.adapter;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.facade.service.TenantDataSourceApi;
import io.gitee.dqcer.mcdull.system.facade.util.Base32Codec;
import io.gitee.dqcer.mcdull.system.facade.vo.RemoteDataSourceKeyVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.util.ReflectionTestUtils;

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
        DataSourceCipher cipher = new DataSourceCipher(KEY);
        cipher.init();

        String encrypted = cipher.encrypt("p@ssw0rd");

        assertNotEquals("p@ssw0rd", encrypted);
        assertTrue(encrypted.startsWith("v1:"));
        assertEquals("p@ssw0rd", cipher.decrypt(encrypted));
    }

    @Test
    void configuredVersionIsUsed() {
        DataSourceCipher cipher = new DataSourceCipher(KEY, "v2");
        cipher.init();

        String encrypted = cipher.encrypt("p@ssw0rd");

        assertTrue(encrypted.startsWith("v2:"));
        assertEquals("p@ssw0rd", cipher.decrypt(encrypted));
    }

    @Test
    void legacyCipherWithoutVersionCanBeDecrypted() {
        DataSourceCipher cipher = new DataSourceCipher(KEY);
        cipher.init();

        String versioned = cipher.encrypt("p@ssw0rd");
        String legacy = versioned.substring("v1:".length());

        assertEquals("p@ssw0rd", cipher.decrypt(legacy));
    }

    @Test
    void invalidKeyIsRejectedOnStartup() {
        DataSourceCipher cipher = new DataSourceCipher("short");

        assertThrows(IllegalStateException.class, cipher::init);
    }

    @Test
    void remoteKeyIsFetchedOnceAtStartup() {
        DataSourceCipher cipher = new DataSourceCipher("");
        RemoteDataSourceKeyVO vo = new RemoteDataSourceKeyVO();
        vo.setKey(Base32Codec.encode(KEY.getBytes(StandardCharsets.UTF_8)));
        vo.setKeyVersion("v2");
        TenantDataSourceApi api = mock(TenantDataSourceApi.class);
        when(api.getDataSourceKey()).thenReturn(InnerResult.success(vo));
        ObjectProvider<TenantDataSourceApi> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(api);
        ReflectionTestUtils.setField(cipher, "tenantDataSourceApiProvider", provider);

        cipher.init();

        String encrypted = cipher.encrypt("p@ssw0rd");
        assertTrue(encrypted.startsWith("v2:"));
        assertEquals("p@ssw0rd", cipher.decrypt(encrypted));
        assertEquals("p@ssw0rd", cipher.decrypt(encrypted));
        verify(api, times(1)).getDataSourceKey();
    }

    @Test
    void remoteFetchFailureFailsFastOnStartup() {
        DataSourceCipher cipher = new DataSourceCipher("");
        TenantDataSourceApi api = mock(TenantDataSourceApi.class);
        when(api.getDataSourceKey()).thenReturn(InnerResult.hystrixFallBack());
        ObjectProvider<TenantDataSourceApi> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(api);
        ReflectionTestUtils.setField(cipher, "tenantDataSourceApiProvider", provider);

        assertThrows(IllegalStateException.class, cipher::init);
    }
}
