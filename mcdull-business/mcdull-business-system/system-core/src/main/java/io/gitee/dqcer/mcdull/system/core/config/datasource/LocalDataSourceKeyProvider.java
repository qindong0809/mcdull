package io.gitee.dqcer.mcdull.system.core.config.datasource;

import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceKey;
import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceKeyProvider;

import java.nio.charset.StandardCharsets;

/**
 * 本地环境变量密钥来源。
 *
 * <p>system 是数据源密钥的持有方：密钥只从平台注入的 {@code MCDULL_DATASOURCE_AES_KEY} 读取，
 * 缺失或长度不符直接启动失败，禁止内置默认密钥。业务服务不持有密钥，由 system-starter 远程拉取。</p>
 *
 * @author dqcer
 */
public final class LocalDataSourceKeyProvider implements DataSourceKeyProvider {

    private static final int KEY_BYTES = 32;

    private final String configuredKey;
    private final String keyVersion;

    public LocalDataSourceKeyProvider(String configuredKey, String keyVersion) {
        this.configuredKey = configuredKey;
        this.keyVersion = keyVersion;
    }

    @Override
    public DataSourceKey load() {
        if (configuredKey == null || configuredKey.isEmpty()) {
            throw new IllegalStateException("MCDULL_DATASOURCE_AES_KEY is missing; expected 32 bytes");
        }
        byte[] raw = configuredKey.getBytes(StandardCharsets.UTF_8);
        if (raw.length != KEY_BYTES) {
            throw new IllegalStateException("MCDULL_DATASOURCE_AES_KEY is invalid; expected 32 bytes");
        }
        return new DataSourceKey(raw, keyVersion);
    }
}
