package io.gitee.dqcer.mcdull.system.facade.config;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.framework.redis.cache.ICache;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantDataSourceResolver;
import io.gitee.dqcer.mcdull.framework.spi.permission.UserPermissionResolver;
import io.gitee.dqcer.mcdull.system.facade.service.TenantDataSourceApi;
import io.gitee.dqcer.mcdull.system.facade.service.adapter.DataSourceCipher;
import io.gitee.dqcer.mcdull.system.facade.service.adapter.DataSourceKeyProvider;
import io.gitee.dqcer.mcdull.system.facade.service.adapter.LocalDataSourceKeyProvider;
import io.gitee.dqcer.mcdull.system.facade.service.adapter.RemoteDataSourceKeyProvider;
import io.gitee.dqcer.mcdull.system.facade.service.def.AuthApiDef;
import io.gitee.dqcer.mcdull.system.facade.util.Base32Codec;
import io.gitee.dqcer.mcdull.system.facade.vo.RemoteDataSourceKeyVO;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SystemAdapterAutoConfigurationTest {

    private static final String KEY = "1024abcd1024abcd1024abcd1024abcd";

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(SystemAdapterAutoConfiguration.class))
            .withPropertyValues("MCDULL_DATASOURCE_AES_KEY=" + KEY)
            .withBean("tenantDataSourceApi", TenantDataSourceApi.class, () -> mock(TenantDataSourceApi.class))
            .withBean("authApi", AuthApiDef.class, () -> mock(AuthApiDef.class))
            .withBean("cache", ICache.class, () -> mock(ICache.class));

    private final ApplicationContextRunner remoteContextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(SystemAdapterAutoConfiguration.class))
            .withPropertyValues("mcdull.datasource.key-source=remote")
            .withBean("tenantDataSourceApi", TenantDataSourceApi.class, this::remoteApi)
            .withBean("authApi", AuthApiDef.class, () -> mock(AuthApiDef.class))
            .withBean("cache", ICache.class, () -> mock(ICache.class));

    @Test
    void adaptersAreRegisteredByDefault() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(DataSourceCipher.class);
            assertThat(context).getBean(DataSourceKeyProvider.class)
                    .isInstanceOf(LocalDataSourceKeyProvider.class);
            assertThat(context).hasSingleBean(TenantDataSourceResolver.class);
            assertThat(context).hasSingleBean(UserPermissionResolver.class);
        });
    }

    @Test
    void remoteKeySourceIsSelectedByProperty() {
        remoteContextRunner.run(context -> {
            assertThat(context).hasSingleBean(DataSourceCipher.class);
            assertThat(context).getBean(DataSourceKeyProvider.class)
                    .isInstanceOf(RemoteDataSourceKeyProvider.class);
        });
    }

    @Test
    void missingLocalKeyFailsFast() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(SystemAdapterAutoConfiguration.class))
                .withBean("tenantDataSourceApi", TenantDataSourceApi.class, () -> mock(TenantDataSourceApi.class))
                .withBean("authApi", AuthApiDef.class, () -> mock(AuthApiDef.class))
                .withBean("cache", ICache.class, () -> mock(ICache.class))
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseMessage("MCDULL_DATASOURCE_AES_KEY is missing; expected 32 bytes");
                });
    }

    @Test
    void localImplementationWinsOverAdapter() {
        TenantDataSourceResolver local = new TenantDataSourceResolver() {
            @Override
            public boolean enabled() {
                return true;
            }

            @Override
            public io.gitee.dqcer.mcdull.framework.spi.datasource.TenantRoutingDecision resolveRouting(
                    String userId, Integer tenantId, Boolean administratorFlag) {
                return null;
            }
        };

        contextRunner
                .withBean("localResolver", TenantDataSourceResolver.class, () -> local)
                .run(context -> {
                    assertThat(context).getBean(TenantDataSourceResolver.class).isSameAs(local);
                });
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
