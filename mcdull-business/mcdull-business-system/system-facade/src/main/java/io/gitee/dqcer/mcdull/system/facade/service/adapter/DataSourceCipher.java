package io.gitee.dqcer.mcdull.system.facade.service.adapter;

import cn.hutool.crypto.symmetric.AES;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.facade.service.TenantDataSourceApi;
import io.gitee.dqcer.mcdull.system.facade.util.Base32Codec;
import io.gitee.dqcer.mcdull.system.facade.vo.RemoteDataSourceKeyVO;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 数据源密码 AES 加解密组件。
 *
 * <p>密钥来源分两种：</p>
 * <ul>
 *   <li>system 服务（metadata 模式）：本地环境变量 {@code MCDULL_DATASOURCE_AES_KEY}，启动时校验；</li>
 *   <li>业务服务（tenant 模式）：不配置本地 key，启动期通过 {@link TenantDataSourceApi#getDataSourceKey()}
 *       从 system 拉取一次，Base32 解码后只保存在内存，不打印日志、不落 Redis、不落盘。</li>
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

    private final String configuredKey;
    private volatile String keyVersion;

    private volatile AES aes;

    /**
     * 仅远程取 key 时需要；本地 key 模式下允许缺省（如 system 自身）。
     * <p>用 ObjectProvider 延迟解析，避免 system 单体装配时与本地 TenantDataSourceApi 实现形成注入环。</p>
     */
    @Autowired(required = false)
    private ObjectProvider<TenantDataSourceApi> tenantDataSourceApiProvider;

    public DataSourceCipher(String configuredKey, String keyVersion) {
        this.configuredKey = configuredKey;
        this.keyVersion = normalizeVersion(keyVersion);
    }

    public DataSourceCipher(String configuredKey) {
        this(configuredKey, DEFAULT_KEY_VERSION);
    }

    @PostConstruct
    public void init() {
        if (configuredKey == null || configuredKey.isEmpty()) {
            // 业务服务未配置本地 key：启动期从 system 拉取一次，失败即启动失败
            this.aes = loadRemoteKey();
            return;
        }
        // 本地 key 一旦配置就必须合法，保持 fail-fast
        byte[] raw = configuredKey.getBytes(StandardCharsets.UTF_8);
        if (raw.length != KEY_BYTES) {
            throw new IllegalStateException(
                    "MCDULL_DATASOURCE_AES_KEY is invalid; expected 32 bytes");
        }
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

    private AES loadRemoteKey() {
        TenantDataSourceApi api = tenantDataSourceApiProvider == null
                ? null : tenantDataSourceApiProvider.getIfAvailable();
        if (api == null) {
            throw new IllegalStateException(
                    "datasource aes key is not configured and remote key api is unavailable");
        }
        InnerResult<RemoteDataSourceKeyVO> result = api.getDataSourceKey();
        if (result == null || !result.isOk()) {
            throw new IllegalStateException("failed to fetch datasource aes key from system");
        }
        RemoteDataSourceKeyVO vo = result.unwrap();
        if (vo == null || vo.getKey() == null || vo.getKey().isBlank()) {
            throw new IllegalStateException("remote datasource aes key is empty");
        }
        byte[] raw;
        try {
            raw = Base32Codec.decode(vo.getKey());
        } catch (RuntimeException ex) {
            throw new IllegalStateException("remote datasource aes key is not valid base32", ex);
        }
        if (raw.length != KEY_BYTES) {
            throw new IllegalStateException("remote datasource aes key is invalid; expected 32 bytes");
        }
        this.keyVersion = normalizeVersion(vo.getKeyVersion());
        return new AES(raw);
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
