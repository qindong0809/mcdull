package io.gitee.dqcer.mcdull.system.starter.tenant;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceKey;
import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceKeyProvider;
import io.gitee.dqcer.mcdull.system.api.service.TenantDataSourceApi;
import io.gitee.dqcer.mcdull.system.api.util.Base32Codec;
import io.gitee.dqcer.mcdull.system.api.vo.RemoteDataSourceKeyVO;
import org.springframework.beans.factory.ObjectProvider;

/**
 * 远程密钥来源，供远程接入 system 的业务服务使用。
 *
 * <p>启动期从 system 拉取一次，密钥只保存在内存，不打印日志、不落 Redis、不落盘。</p>
 *
 * @author dqcer
 */
public final class RemoteDataSourceKeyProvider implements DataSourceKeyProvider {

    private static final int KEY_BYTES = 32;

    private final ObjectProvider<TenantDataSourceApi> tenantDataSourceApiProvider;

    public RemoteDataSourceKeyProvider(ObjectProvider<TenantDataSourceApi> tenantDataSourceApiProvider) {
        this.tenantDataSourceApiProvider = tenantDataSourceApiProvider;
    }

    @Override
    public DataSourceKey load() {
        TenantDataSourceApi api = tenantDataSourceApiProvider == null
                ? null : tenantDataSourceApiProvider.getIfAvailable();
        if (api == null) {
            throw new IllegalStateException(
                    "datasource aes key api is unavailable; declare @EnableSystemFeignClients on the application class");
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
        return new DataSourceKey(raw, vo.getKeyVersion());
    }
}
