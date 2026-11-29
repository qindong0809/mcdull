package io.gitee.dqcer.mcdull.system.facade.service.adapter;

/**
 * 数据源 AES 密钥及其版本。
 *
 * @param raw     32 字节原始密钥
 * @param version 密钥版本，用于密文前缀
 * @author dqcer
 */
public record DataSourceKey(byte[] raw, String version) {

    public DataSourceKey {
        if (raw == null) {
            throw new IllegalArgumentException("datasource aes key is null");
        }
        raw = raw.clone();
    }

    @Override
    public byte[] raw() {
        return raw.clone();
    }
}
