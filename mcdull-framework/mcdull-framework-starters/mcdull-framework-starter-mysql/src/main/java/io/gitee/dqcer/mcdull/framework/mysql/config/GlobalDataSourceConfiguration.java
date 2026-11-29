package io.gitee.dqcer.mcdull.framework.mysql.config;

import io.gitee.dqcer.mcdull.framework.mysql.datasource.GlobalDataRoutingDataSource;
import io.gitee.dqcer.mcdull.framework.mysql.routing.SwitchableDataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 动态数据源 Bean 的独立装配入口。
 *
 * <p>不能把该 Bean 直接声明在 {@link MysqlAutoConfiguration} 内：后者自身通过
 * {@code @Resource DataSource} 使用该实例，若由同一个配置类提供，会形成 Bean 创建回环。</p>
 *
 * @author dqcer
 */
@Configuration(proxyBeanMethods = false)
public class GlobalDataSourceConfiguration {

    @Bean
    @ConditionalOnMissingBean(SwitchableDataSource.class)
    public SwitchableDataSource globalDataRoutingDataSource() {
        return new GlobalDataRoutingDataSource();
    }
}
