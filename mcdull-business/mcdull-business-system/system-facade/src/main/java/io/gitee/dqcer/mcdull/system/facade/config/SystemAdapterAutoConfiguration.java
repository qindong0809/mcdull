package io.gitee.dqcer.mcdull.system.facade.config;

import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantDataSourceResolver;
import io.gitee.dqcer.mcdull.framework.spi.permission.UserPermissionResolver;
import io.gitee.dqcer.mcdull.system.facade.service.adapter.DataSourceCipher;
import io.gitee.dqcer.mcdull.system.facade.service.adapter.TenantDataSourceFeignResolver;
import io.gitee.dqcer.mcdull.system.facade.service.adapter.UserPermissionFeignResolver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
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
 * @author dqcer
 */
@AutoConfiguration
public class SystemAdapterAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(DataSourceCipher.class)
    public DataSourceCipher dataSourceCipher(
            @Value("${MCDULL_DATASOURCE_AES_KEY:}") String configuredKey,
            @Value("${MCDULL_DATASOURCE_AES_VERSION:v1}") String keyVersion) {
        return new DataSourceCipher(configuredKey, keyVersion);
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
}
