package io.gitee.dqcer.mcdull.system.starter;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.framework.redis.cache.ICache;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantDataSourceResolver;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantRoutingDecision;
import io.gitee.dqcer.mcdull.framework.spi.permission.UserPermissionResolver;
import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceCipher;
import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceKey;
import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceKeyProvider;
import io.gitee.dqcer.mcdull.system.api.service.PlatformDatasourceApi;
import io.gitee.dqcer.mcdull.system.api.service.TenantDataSourceApi;
import io.gitee.dqcer.mcdull.system.api.service.def.AuthApiDef;
import io.gitee.dqcer.mcdull.system.api.util.Base32Codec;
import io.gitee.dqcer.mcdull.system.api.vo.RemoteDataSourceKeyVO;
import io.gitee.dqcer.mcdull.system.starter.tenant.RemoteDataSourceKeyProvider;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SystemRemoteAutoConfigurationTest {

    private static final String KEY = "1024abcd1024abcd1024abcd1024abcd";

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(SystemRemoteAutoConfiguration.class))
            .withBean("tenantDataSourceApi", TenantDataSourceApi.class, this::remoteApi)
            .withBean("platformDatasourceApi", PlatformDatasourceApi.class,
                    () -> mock(PlatformDatasourceApi.class))
            .withBean("authApi", AuthApiDef.class, () -> mock(AuthApiDef.class))
            .withBean("cache", ICache.class, () -> mock(ICache.class));

    @Test
    void remoteAdaptersAreRegistered() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(DataSourceCipher.class);
            assertThat(context).getBean(DataSourceKeyProvider.class)
                    .isInstanceOf(RemoteDataSourceKeyProvider.class);
            assertThat(context).hasSingleBean(TenantDataSourceResolver.class);
            assertThat(context).hasSingleBean(UserPermissionResolver.class);
        });
    }

    @Test
    void remoteKeyFetchFailureFailsFast() {
        TenantDataSourceApi failing = mock(TenantDataSourceApi.class);
        when(failing.getDataSourceKey()).thenReturn(InnerResult.hystrixFallBack());

        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(SystemRemoteAutoConfiguration.class))
                .withBean("tenantDataSourceApi", TenantDataSourceApi.class, () -> failing)
                .withBean("authApi", AuthApiDef.class, () -> mock(AuthApiDef.class))
                .withBean("cache", ICache.class, () -> mock(ICache.class))
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseMessage("failed to fetch datasource aes key from system");
                });
    }

    /**
     * 单体合并部署：system-core 自带本地密钥来源，starter 必须让位。
     */
    @Test
    void localKeyProviderWinsOverRemote() {
        DataSourceKeyProvider local = () -> new DataSourceKey(KEY.getBytes(StandardCharsets.UTF_8), "v1");

        contextRunner
                .withBean("localDataSourceKeyProvider", DataSourceKeyProvider.class, () -> local)
                .run(context -> {
                    assertThat(context).getBean(DataSourceKeyProvider.class).isSameAs(local);
                    assertThat(context).hasSingleBean(DataSourceCipher.class);
                });
    }

    @Test
    void localResolverWinsOverAdapter() {
        TenantDataSourceResolver local = new TenantDataSourceResolver() {
            @Override
            public boolean enabled() {
                return true;
            }

            @Override
            public TenantRoutingDecision resolveRouting(String userId, Integer tenantId, Boolean administratorFlag) {
                return null;
            }
        };

        contextRunner
                .withBean("localResolver", TenantDataSourceResolver.class, () -> local)
                .run(context -> assertThat(context).getBean(TenantDataSourceResolver.class).isSameAs(local));
    }

    private TenantDataSourceApi remoteApi() {
        RemoteDataSourceKeyVO vo = new RemoteDataSourceKeyVO();
        vo.setKey(Base32Codec.encode(KEY.getBytes(StandardCharsets.UTF_8)));
        vo.setKeyVersion("v1");
        TenantDataSourceApi api = mock(TenantDataSourceApi.class);
        when(api.getDataSourceKey()).thenReturn(InnerResult.success(vo));
        return api;
    }
}
