package io.gitee.dqcer.mcdull.system.core.config.datasource;

import io.gitee.dqcer.mcdull.framework.spi.datasource.SchedulerDataSourceResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * system 侧调度库数据源解析装配。
 *
 * <p>system-core 注册本地实现；业务服务的 system-starter 远程实现带
 * {@code @ConditionalOnMissingBean}，在 system 单体中自动让位。</p>
 *
 * @author dqcer
 */
@Configuration(proxyBeanMethods = false)
public class SchedulerDataSourceResolverConfiguration {

    @Bean
    public SchedulerDataSourceResolver localSchedulerDataSourceResolver(Environment environment) {
        return new LocalSchedulerDataSourceResolver(environment);
    }
}
