package io.gitee.dqcer.mcdull.system.core.config.datasource;

import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceCipher;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalDataSourceKeyProviderTest {

    private static final String KEY = "1024abcd1024abcd1024abcd1024abcd";

    @Test
    void configuredKeyAndVersionAreUsed() {
        DataSourceCipher cipher = new DataSourceCipher(new LocalDataSourceKeyProvider(KEY, "v2"));
        cipher.init();

        String encrypted = cipher.encrypt("p@ssw0rd");

        assertTrue(encrypted.startsWith("v2:"));
        assertEquals("p@ssw0rd", cipher.decrypt(encrypted));
    }

    @Test
    void missingKeyIsRejectedOnStartup() {
        DataSourceCipher cipher = new DataSourceCipher(new LocalDataSourceKeyProvider(null, "v1"));

        IllegalStateException ex = assertThrows(IllegalStateException.class, cipher::init);
        assertTrue(ex.getMessage().contains("MCDULL_DATASOURCE_AES_KEY is missing"));
    }

    @Test
    void shortKeyIsRejectedOnStartup() {
        DataSourceCipher cipher = new DataSourceCipher(new LocalDataSourceKeyProvider("short", "v1"));

        IllegalStateException ex = assertThrows(IllegalStateException.class, cipher::init);
        assertTrue(ex.getMessage().contains("MCDULL_DATASOURCE_AES_KEY is invalid"));
    }
}
