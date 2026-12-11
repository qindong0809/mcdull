package io.gitee.dqcer.mcdull.system.starter;

import io.gitee.dqcer.mcdull.framework.spi.datasource.SchedulerDataSourceResolver;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantDataSourceResolver;
import io.gitee.dqcer.mcdull.framework.spi.permission.UserPermissionResolver;
import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceCipher;
import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceKeyProvider;
import io.gitee.dqcer.mcdull.system.api.service.PlatformDatasourceApi;
import io.gitee.dqcer.mcdull.system.api.service.TenantDataSourceApi;
import io.gitee.dqcer.mcdull.system.api.service.fallback.AuditApiFallback;
import io.gitee.dqcer.mcdull.system.api.service.fallback.AuthApiFallback;
import io.gitee.dqcer.mcdull.system.api.service.fallback.ConfigApiFallback;
import io.gitee.dqcer.mcdull.system.api.service.fallback.IpRegionApiFallback;
import io.gitee.dqcer.mcdull.system.api.service.fallback.PlatformDatasourceApiFallback;
import io.gitee.dqcer.mcdull.system.api.service.fallback.TenantApiFallback;
import io.gitee.dqcer.mcdull.system.api.service.fallback.TenantDataSourceApiFallback;
import io.gitee.dqcer.mcdull.system.starter.permission.UserPermissionFeignResolver;
import io.gitee.dqcer.mcdull.system.starter.scheduler.SchedulerDataSourceFeignResolver;
import io.gitee.dqcer.mcdull.system.starter.tenant.RemoteDataSourceKeyProvider;
import io.gitee.dqcer.mcdull.system.starter.tenant.TenantDataSourceFeignResolver;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * 远程接入 system 的自动装配。
 *
 * <p>引入 system-starter 即表示本服务以远程方式消费 system：注册 framework SPI 的 Feign 适配器、
 * 从 system 拉取数据源密钥的 {@link RemoteDataSourceKeyProvider}，以及 Feign 降级实现。
 * Feign 代理本身仍由启动类上的 {@link EnableSystemFeignClients} 激活。</p>
 *
 * <p>system-core 不依赖本模块，它在自己的配置里注册本地密钥来源。单体合并部署时两者同时在
 * classpath 上，这里统一用 {@code @ConditionalOnMissingBean} 让本地实现优先。</p>
 *
 * @author dqcer
 */
@AutoConfiguration
public class SystemRemoteAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(DataSourceKeyProvider.class)
    public DataSourceKeyProvider remoteDataSourceKeyProvider(
            ObjectProvider<TenantDataSourceApi> tenantDataSourceApiProvider) {
        return new RemoteDataSourceKeyProvider(tenantDataSourceApiProvider);
    }

    @Bean
    @ConditionalOnMissingBean(DataSourceCipher.class)
    public DataSourceCipher dataSourceCipher(DataSourceKeyProvider dataSourceKeyProvider) {
        return new DataSourceCipher(dataSourceKeyProvider);
    }

    @Bean
    @ConditionalOnMissingBean(TenantDataSourceResolver.class)
    public TenantDataSourceResolver tenantDataSourceResolver() {
        return new TenantDataSourceFeignResolver();
    }

    @Bean
    @ConditionalOnMissingBean(SchedulerDataSourceResolver.class)
    public SchedulerDataSourceResolver schedulerDataSourceResolver(PlatformDatasourceApi platformDatasourceApi,
                                                                   DataSourceCipher dataSourceCipher) {
        return new SchedulerDataSourceFeignResolver(platformDatasourceApi, dataSourceCipher);
    }

    @Bean
    @ConditionalOnMissingBean(UserPermissionResolver.class)
    public UserPermissionResolver userPermissionResolver() {
        return new UserPermissionFeignResolver();
    }

    /**
     * Feign 降级实现只供 {@code @RpcClient(fallback = ...)} 内部取用，
     * 不作为业务注入候选，避免与 Feign 代理同时实现同一契约时产生歧义。
     */
    @Bean(autowireCandidate = false)
    @ConditionalOnMissingBean(AuthApiFallback.class)
    public AuthApiFallback authApiFallback() {
        return new AuthApiFallback();
    }

    @Bean(autowireCandidate = false)
    @ConditionalOnMissingBean(AuditApiFallback.class)
    public AuditApiFallback auditApiFallback() {
        return new AuditApiFallback();
    }

    @Bean(autowireCandidate = false)
    @ConditionalOnMissingBean(ConfigApiFallback.class)
    public ConfigApiFallback configApiFallback() {
        return new ConfigApiFallback();
    }

    @Bean(autowireCandidate = false)
    @ConditionalOnMissingBean(IpRegionApiFallback.class)
    public IpRegionApiFallback ipRegionApiFallback() {
        return new IpRegionApiFallback();
    }

    @Bean(autowireCandidate = false)
    @ConditionalOnMissingBean(TenantDataSourceApiFallback.class)
    public TenantDataSourceApiFallback tenantDataSourceApiFallback() {
        return new TenantDataSourceApiFallback();
    }

    @Bean(autowireCandidate = false)
    @ConditionalOnMissingBean(TenantApiFallback.class)
    public TenantApiFallback tenantApiFallback() {
        return new TenantApiFallback();
    }

    @Bean(autowireCandidate = false)
    @ConditionalOnMissingBean(PlatformDatasourceApiFallback.class)
    public PlatformDatasourceApiFallback platformDatasourceApiFallback() {
        return new PlatformDatasourceApiFallback();
    }
}
