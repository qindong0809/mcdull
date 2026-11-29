package io.gitee.dqcer.mcdull.system.facade.config;

import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantDataSourceResolver;
import io.gitee.dqcer.mcdull.framework.spi.permission.UserPermissionResolver;
import io.gitee.dqcer.mcdull.system.facade.service.TenantDataSourceApi;
import io.gitee.dqcer.mcdull.system.facade.service.adapter.DataSourceCipher;
import io.gitee.dqcer.mcdull.system.facade.service.adapter.DataSourceKeyProvider;
import io.gitee.dqcer.mcdull.system.facade.service.adapter.LocalDataSourceKeyProvider;
import io.gitee.dqcer.mcdull.system.facade.service.adapter.RemoteDataSourceKeyProvider;
import io.gitee.dqcer.mcdull.system.facade.service.adapter.TenantDataSourceFeignResolver;
import io.gitee.dqcer.mcdull.system.facade.service.adapter.UserPermissionFeignResolver;
import io.gitee.dqcer.mcdull.system.facade.service.hystrix.AuthApiHystrix;
import io.gitee.dqcer.mcdull.system.facade.service.hystrix.ConfigApiHystrix;
import io.gitee.dqcer.mcdull.system.facade.service.hystrix.IpRegionApiFallback;
import io.gitee.dqcer.mcdull.system.facade.service.hystrix.TenantDataSourceApiHystrix;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;

/**
 * system 消费侧 SDK 自动装配。
 *
 * <p>把 facade 中的 Feign SPI 适配器以 {@code @Bean} 显式注册，替代宽泛包扫描下的无条件
 * {@code @Component}。依赖本 facade 即表示消费 system 能力，无需额外开关。</p>
 *
 * <p>依赖的 Feign 客户端由消费方通过 {@code @EnableSystemFeignClients} 激活；单体合并部署
 * （含 system-impl）时本地实现带 {@code @Primary}，这里用 {@code @ConditionalOnMissingBean}
 * 让本地实现优先。适配器内部仍通过 {@code @Resource} 注入 Feign 客户端与缓存。</p>
 *
 * <p>数据源密钥来源由 {@code mcdull.datasource.key-source} 显式指定：
 * system 使用 {@code local}，业务服务使用 {@code remote}，默认 {@code local}。</p>
 *
 * @author dqcer
 */
@AutoConfiguration
public class SystemAdapterAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(DataSourceKeyProvider.class)
    @ConditionalOnProperty(name = "mcdull.datasource.key-source", havingValue = "local", matchIfMissing = true)
    public DataSourceKeyProvider localDataSourceKeyProvider(
            @Value("${MCDULL_DATASOURCE_AES_KEY:}") String configuredKey,
            @Value("${MCDULL_DATASOURCE_AES_VERSION:v1}") String keyVersion) {
        return new LocalDataSourceKeyProvider(configuredKey, keyVersion);
    }

    @Bean
    @ConditionalOnMissingBean(DataSourceKeyProvider.class)
    @ConditionalOnProperty(name = "mcdull.datasource.key-source", havingValue = "remote")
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
    @ConditionalOnMissingBean(UserPermissionResolver.class)
    public UserPermissionResolver userPermissionResolver() {
        return new UserPermissionFeignResolver();
    }

    /**
     * Feign 降级实现只供 {@code @RpcClient(fallback = ...)} 内部取用，
     * 不作为业务注入候选，避免与 Feign 代理同时实现同一契约时产生歧义。
     */
    @Bean(autowireCandidate = false)
    @ConditionalOnMissingBean(AuthApiHystrix.class)
    public AuthApiHystrix authApiFallback() {
        return new AuthApiHystrix();
    }

    @Bean(autowireCandidate = false)
    @ConditionalOnMissingBean(ConfigApiHystrix.class)
    public ConfigApiHystrix configApiFallback() {
        return new ConfigApiHystrix();
    }

    @Bean(autowireCandidate = false)
    @ConditionalOnMissingBean(IpRegionApiFallback.class)
    public IpRegionApiFallback ipRegionApiFallback() {
        return new IpRegionApiFallback();
    }

    @Bean(autowireCandidate = false)
    @ConditionalOnMissingBean(TenantDataSourceApiHystrix.class)
    public TenantDataSourceApiHystrix tenantDataSourceApiFallback() {
        return new TenantDataSourceApiHystrix();
    }
}
