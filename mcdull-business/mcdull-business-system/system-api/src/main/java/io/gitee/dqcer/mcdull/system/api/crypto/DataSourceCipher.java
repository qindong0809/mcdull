package io.gitee.dqcer.mcdull.system.api.crypto;

import cn.hutool.crypto.symmetric.AES;
import jakarta.annotation.PostConstruct;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 数据源密码 AES 加解密组件。
 *
 * <p>密文格式属于 system 对外发布的契约：system 写入密文，各业务服务读出后解密，
 * 双方必须用同一套算法，因此放在 system-api。本组件只负责加解密，
 * 密钥来源由 {@link DataSourceKeyProvider} 按服务角色提供：</p>
 * <ul>
 *   <li>system 服务：system-core 注册本地环境变量 {@code MCDULL_DATASOURCE_AES_KEY} 来源；</li>
 *   <li>业务服务：system-starter 注册远程来源，启动期通过
 *       {@code TenantDataSourceApi.getDataSourceKey()} 从 system 拉取一次。</li>
 * </ul>
 *
 * <p>密文格式：{@code v1:BASE64(...)}；无版本前缀的旧密文仍可解密，保证平滑迁移。</p>
 *
 * @author dqcer
 */
public class DataSourceCipher {

    private static final String DEFAULT_KEY_VERSION = "v1";
    private static final String VERSION_SEPARATOR = ":";
    private static final int KEY_BYTES = 32;

    private final DataSourceKeyProvider keyProvider;

    private volatile String keyVersion;
    private volatile AES aes;

    public DataSourceCipher(DataSourceKeyProvider keyProvider) {
        if (keyProvider == null) {
            throw new IllegalArgumentException("dataSourceKeyProvider is required");
        }
        this.keyProvider = keyProvider;
    }

    @PostConstruct
    public void init() {
        DataSourceKey key = keyProvider.load();
        byte[] raw = key.raw();
        if (raw.length != KEY_BYTES) {
            throw new IllegalStateException("datasource aes key is invalid; expected 32 bytes");
        }
        this.keyVersion = normalizeVersion(key.version());
        this.aes = new AES(raw);
    }

    public String encrypt(String plain) {
        AES cipher = aes();
        String body = Base64.getEncoder().encodeToString(
                cipher.encrypt(plain.getBytes(StandardCharsets.UTF_8)));
        return keyVersion + VERSION_SEPARATOR + body;
    }

    public String decrypt(String cipher) {
        String body = stripVersion(cipher);
        return new String(aes().decrypt(Base64.getDecoder().decode(body)), StandardCharsets.UTF_8);
    }

    private AES aes() {
        if (aes == null) {
            throw new IllegalStateException("datasource aes key is not initialized");
        }
        return aes;
    }

    private static String normalizeVersion(String version) {
        return version == null || version.isBlank() ? DEFAULT_KEY_VERSION : version;
    }

    private String stripVersion(String cipher) {
        if (cipher == null || cipher.isBlank()) {
            throw new IllegalStateException("datasource cipher is blank");
        }
        int index = cipher.indexOf(VERSION_SEPARATOR);
        if (index > 0) {
            return cipher.substring(index + 1);
        }
        // 兼容存量的无版本前缀密文
        return cipher;
    }
}
