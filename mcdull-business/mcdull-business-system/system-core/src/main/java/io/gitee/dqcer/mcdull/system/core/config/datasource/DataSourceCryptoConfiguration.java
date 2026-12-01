package io.gitee.dqcer.mcdull.system.core.config.datasource;

import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceCipher;
import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceKeyProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * system 侧的数据源密码加解密装配。
 *
 * <p>system 持有密钥，固定使用本地来源；业务服务的远程来源由 system-starter 装配。
 * 密钥来源由"引入了哪个模块"决定，不再通过配置项切换。单体合并部署时 starter 中的
 * 同类 Bean 带 {@code @ConditionalOnMissingBean}，会让位给这里的本地实现。</p>
 *
 * @author dqcer
 */
@Configuration(proxyBeanMethods = false)
public class DataSourceCryptoConfiguration {

    @Bean
    public DataSourceKeyProvider localDataSourceKeyProvider(
            @Value("${MCDULL_DATASOURCE_AES_KEY:}") String configuredKey,
            @Value("${MCDULL_DATASOURCE_AES_VERSION:v1}") String keyVersion) {
        return new LocalDataSourceKeyProvider(configuredKey, keyVersion);
    }

    @Bean
    public DataSourceCipher dataSourceCipher(DataSourceKeyProvider dataSourceKeyProvider) {
        return new DataSourceCipher(dataSourceKeyProvider);
    }
}
