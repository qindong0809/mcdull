package io.gitee.dqcer.mcdull.system.facade.service.adapter;

import java.nio.charset.StandardCharsets;

/**
 * 本地环境变量密钥来源，供 system 等元数据服务使用。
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
