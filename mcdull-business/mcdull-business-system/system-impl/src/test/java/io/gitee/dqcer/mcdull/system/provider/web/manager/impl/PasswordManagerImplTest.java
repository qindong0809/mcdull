package io.gitee.dqcer.mcdull.system.provider.web.manager.impl;

import cn.hutool.crypto.symmetric.AES;
import io.gitee.dqcer.mcdull.framework.base.util.Sha1Util;
import io.gitee.dqcer.mcdull.framework.security.PasswordUtil;
import io.gitee.dqcer.mcdull.system.provider.config.PasswordProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordManagerImplTest {

    private static final String RAW = "mcdull@2026";

    private static final String DEFAULT_KEY = "1024abcd1024abcd1024abcd1024abcd";

    private static final String CUSTOM_KEY = "mcdull0123456789mcdull0123456789";

    private PasswordManagerImpl manager;
    private PasswordProperties properties;

    @BeforeEach
    void setUp() {
        properties = new PasswordProperties();
        properties.setAesKey(DEFAULT_KEY);
        manager = new PasswordManagerImpl();
        ReflectionTestUtils.setField(manager, "properties", properties);
    }

    @Test
    void propertiesShipWithoutUsableDefaults() {
        PasswordProperties fresh = new PasswordProperties();
        assertNull(fresh.getAesKey(), "aes-key 不得内置默认值");
        assertFalse(fresh.isLegacyEnabled(), "SHA1 兼容必须默认关闭");
    }

    @Test
    void initRejectsBlankKey() {
        properties.setAesKey(" ");
        assertThrows(IllegalStateException.class, manager::init);
    }

    @Test
    void initRejectsDefaultKeyOutsideDevProfiles() {
        ReflectionTestUtils.setField(manager, "environment", environment("prod"));
        assertThrows(IllegalStateException.class, manager::init);
    }

    @Test
    void initAllowsDefaultKeyInLocalProfile() {
        ReflectionTestUtils.setField(manager, "environment", environment("local"));
        manager.init();
    }

    @Test
    void initAcceptsInjectedKeyInProd() {
        properties.setAesKey(CUSTOM_KEY);
        ReflectionTestUtils.setField(manager, "environment", environment("prod"));
        manager.init();
    }

    @Test
    void webProtocolIsBase64AesAndUnchanged() {
        String web = webPassword(RAW, properties.getAesKey());
        assertEquals(RAW, manager.decrypt(web));
        assertEquals("", manager.decrypt("not-base64"));
    }

    @Test
    void matchesLegacySha1OnlyWhenExplicitlyEnabled() {
        properties.setLegacyEnabled(true);
        String web = webPassword(RAW, properties.getAesKey());
        assertTrue(manager.matches(web, Sha1Util.getSha1(RAW)));
        assertFalse(manager.matches(web, Sha1Util.getSha1("another")));

        properties.setLegacyEnabled(false);
        assertFalse(manager.matches(web, Sha1Util.getSha1(RAW)), "默认关闭时必须拒绝 SHA1");
    }

    @Test
    void matchesBcrypt() {
        String web = webPassword(RAW, properties.getAesKey());
        assertTrue(manager.matches(web, PasswordUtil.encode(RAW)));
        assertFalse(manager.matches(web, PasswordUtil.encode("another")));
    }

    @Test
    void matchesSeedPasswordInBcrypt() {
        // 种子数据口令：Admin@123（原 SHA1 存储，已改为 BCrypt）
        String web = webPassword("Admin@123", properties.getAesKey());
        assertTrue(manager.matches(web,
                "$2a$12$p0YZOtNeXqMIhTlJT.hBgOMMUsqZFfLMrcTvFY2UtdthhEb2YnBdq"));
    }

    @Test
    void rejectLegacyWhenDisabled() {
        properties.setLegacyEnabled(false);
        String web = webPassword(RAW, properties.getAesKey());
        assertFalse(manager.matches(web, Sha1Util.getSha1(RAW)));
    }

    @Test
    void rejectUnknownFormat() {
        String web = webPassword(RAW, properties.getAesKey());
        assertFalse(manager.matches(web, "unknown-format-value"));
    }

    @Test
    void needsUpgradeOnlyForLegacy() {
        properties.setLegacyEnabled(true);
        assertTrue(manager.needsUpgrade(Sha1Util.getSha1(RAW)));
        assertFalse(manager.needsUpgrade(PasswordUtil.encode(RAW)));
        properties.setLegacyEnabled(false);
        assertFalse(manager.needsUpgrade(Sha1Util.getSha1(RAW)));
    }

    @Test
    void encodeAndEncodeFromWebProduceBcrypt() {
        String encoded = manager.encode(RAW);
        assertTrue(encoded.matches("^\\$2[aby]\\$\\d{2}\\$.{53}$"));
        assertTrue(PasswordUtil.matches(RAW, encoded));

        String web = webPassword(RAW, properties.getAesKey());
        String fromWeb = manager.encodeFromWeb(web);
        assertNotEquals(fromWeb, web);
        assertTrue(PasswordUtil.matches(RAW, fromWeb));
    }

    private MockEnvironment environment(String... profiles) {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles(profiles);
        return environment;
    }

    private String webPassword(String raw, String key) {
        byte[] encrypted = new AES(key.getBytes(StandardCharsets.UTF_8))
                .encrypt(raw.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(encrypted);
    }
}
