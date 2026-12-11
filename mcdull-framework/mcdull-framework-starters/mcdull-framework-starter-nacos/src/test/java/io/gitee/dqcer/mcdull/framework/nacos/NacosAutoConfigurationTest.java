package io.gitee.dqcer.mcdull.framework.nacos;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.autoconfigure.metrics.MeterRegistryCustomizer;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.cloud.client.serviceregistry.AbstractAutoServiceRegistration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.ContextClosedEvent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Nacos 自动装配：仅注册中心、不加载配置中心，并校验关闭时注销补偿。
 */
class NacosAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(NacosAutoConfiguration.class))
            .withUserConfiguration(RegistrationStubConfig.class);

    @Test
    @DisplayName("1. 装配 Prometheus 指标标签与服务关闭监听器，且不加载配置中心日志监听器")
    void testDiscoveryOnlyAutoConfiguration() {
        runner.withPropertyValues("spring.application.name=demo-service").run(context -> {
            assertThat(context).hasSingleBean(PrometheusConfiguration.class);
            assertThat(context).hasSingleBean(ShutdownDiscovery.class);
            // 架构承诺：Nacos 仅作注册中心，不得把配置中心监听器装进容器
            assertThat(context).doesNotHaveBean(LogLevelListener.class);

            MeterRegistry registry = new SimpleMeterRegistry();
            Object customizer = context.getBean("appMetricsCommonTags");
            assertThat(customizer).isInstanceOf(MeterRegistryCustomizer.class);
            ((MeterRegistryCustomizer<MeterRegistry>) customizer).customize(registry);
            assertThat(registry.counter("any").getId().getTag("application")).isEqualTo("demo-service");
        });
    }

    @Test
    @DisplayName("2. 容器关闭事件触发服务注销补偿")
    void testShutdownDiscoveryDestroysRegistration() {
        runner.run(context -> {
            AbstractAutoServiceRegistration<?> registration =
                    context.getBean(AbstractAutoServiceRegistration.class);
            ShutdownDiscovery discovery = context.getBean(ShutdownDiscovery.class);

            discovery.onApplicationEvent(new ContextClosedEvent(context));

            verify(registration).destroy();
        });
    }

    @Test
    @DisplayName("3. 类路径缺少 MeterRegistry 时不装配 Prometheus 配置")
    void testPrometheusSkippedWithoutMeterRegistry() {
        runner.withClassLoader(new FilteredClassLoader(MeterRegistry.class)).run(context -> {
            assertThat(context).doesNotHaveBean(PrometheusConfiguration.class);
            assertThat(context).doesNotHaveBean("appMetricsCommonTags");
            assertThat(context).hasSingleBean(ShutdownDiscovery.class);
        });
    }

    @Configuration(proxyBeanMethods = false)
    static class RegistrationStubConfig {

        @Bean
        AbstractAutoServiceRegistration<?> autoServiceRegistration() {
            return mock(AbstractAutoServiceRegistration.class);
        }
    }
}
