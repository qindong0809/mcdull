package io.gitee.dqcer.mcdull.framework.integration.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;

/**
 * Auto-configuration for integration system clients.
 *
 * <p>常驻装配：{@link IntegrationClientRegistrar} 只在扫描到 {@code @IntegrationApi} 契约时才注册客户端，
 * 没有契约时自动退化为空操作。不能用 {@code @ConditionalOnProperty(prefix = "mcdull.integration",
 * name = "clients")} 做开关——该属性只有嵌套子键时 {@code containsProperty} 返回 false，会导致整个 starter 永不激活。
 *
 * @author dqcer
 * @since 1.0.0
 */
@AutoConfiguration
@EnableConfigurationProperties(IntegrationClientProperties.class)
@Import(IntegrationClientRegistrar.class)
public class IntegrationAutoConfiguration {
}
