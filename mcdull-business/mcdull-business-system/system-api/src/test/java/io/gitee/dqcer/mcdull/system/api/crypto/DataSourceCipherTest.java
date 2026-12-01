package io.gitee.dqcer.mcdull.system.api.crypto;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataSourceCipherTest {

    private static final String KEY = "1024abcd1024abcd1024abcd1024abcd";

    @Test
    void encryptThenDecrypt() {
        DataSourceCipher cipher = cipher(KEY, "v1");

        String encrypted = cipher.encrypt("p@ssw0rd");

        assertNotEquals("p@ssw0rd", encrypted);
        assertTrue(encrypted.startsWith("v1:"));
        assertEquals("p@ssw0rd", cipher.decrypt(encrypted));
    }

    @Test
    void configuredVersionIsUsed() {
        DataSourceCipher cipher = cipher(KEY, "v2");

        String encrypted = cipher.encrypt("p@ssw0rd");

        assertTrue(encrypted.startsWith("v2:"));
        assertEquals("p@ssw0rd", cipher.decrypt(encrypted));
    }

    @Test
    void blankVersionFallsBackToV1() {
        DataSourceCipher cipher = cipher(KEY, " ");

        assertTrue(cipher.encrypt("p@ssw0rd").startsWith("v1:"));
    }

    @Test
    void legacyCipherWithoutVersionCanBeDecrypted() {
        DataSourceCipher cipher = cipher(KEY, "v1");

        String versioned = cipher.encrypt("p@ssw0rd");
        String legacy = versioned.substring("v1:".length());

        assertEquals("p@ssw0rd", cipher.decrypt(legacy));
    }

    @Test
    void keyOfWrongLengthIsRejectedOnStartup() {
        DataSourceCipher cipher = new DataSourceCipher(
                () -> new DataSourceKey("short".getBytes(StandardCharsets.UTF_8), "v1"));

        assertThrows(IllegalStateException.class, cipher::init);
    }

    @Test
    void useBeforeInitIsRejected() {
        DataSourceCipher cipher = new DataSourceCipher(
                () -> new DataSourceKey(KEY.getBytes(StandardCharsets.UTF_8), "v1"));

        assertThrows(IllegalStateException.class, () -> cipher.encrypt("p@ssw0rd"));
    }

    private DataSourceCipher cipher(String key, String version) {
        DataSourceCipher cipher = new DataSourceCipher(
                () -> new DataSourceKey(key.getBytes(StandardCharsets.UTF_8), version));
        cipher.init();
        return cipher;
    }
}
