package io.gitee.dqcer.mcdull.framework.tag.config;

import feign.RequestInterceptor;
import io.gitee.dqcer.mcdull.framework.spi.AsyncContextPropagator;
import io.gitee.dqcer.mcdull.framework.tag.EnvTagContext;
import io.gitee.dqcer.mcdull.framework.tag.context.EnvTagContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ReactiveWebApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class TagAutoConfigurationTest {

    // 模拟普通 Servlet 业务微服务上下文
    private final WebApplicationContextRunner servletContextRunner = new WebApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(TagContextAutoConfiguration.class, TagAutoConfiguration.class));

    // 模拟 WebFlux 网关响应式上下文
    private final ReactiveWebApplicationContextRunner reactiveContextRunner = new ReactiveWebApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(TagContextAutoConfiguration.class, TagAutoConfiguration.class));

    @AfterEach
    void tearDown() {
        EnvTagContextHolder.clear();
    }

    @Test
    @DisplayName("1. Servlet 业务微服务环境：自动装配 ServletFilter、Feign拦截器与异步上下文传播器，且不加载网关 WebFilter")
    void testServletMicroserviceAutoConfiguration() {
        servletContextRunner.run(context -> {
            assertThat(context).hasSingleBean(TagProperties.class);
            assertThat(context).hasBean("envTagContextPropagator");
            assertThat(context).getBean("envTagContextPropagator").isInstanceOf(AsyncContextPropagator.class);

            // 验证 Servlet 过滤器已注册
            assertThat(context).hasBean("envTagServletFilter");
            assertThat(context).getBean("envTagServletFilter").isInstanceOf(FilterRegistrationBean.class);

            // 验证 OpenFeign 拦截器已注册
            assertThat(context).hasSingleBean(RequestInterceptor.class);

            // 验证隔离性：Servlet 环境下绝不能加载网关专用的 prodEnvTagCleanFilter
            assertThat(context).doesNotHaveBean("prodEnvTagCleanFilter");
        });
    }

    @Test
    @DisplayName("2. WebFlux 网关（dev 开发环境）：跳过 ServletFilter，且不激活生产环境防伪造清洗过滤器")
    void testReactiveGatewayDevAutoConfiguration() {
        reactiveContextRunner
            .withPropertyValues("spring.profiles.active=dev")
            .run(context -> {
                assertThat(context).hasSingleBean(TagProperties.class);
                assertThat(context).hasBean("envTagContextPropagator");

                // 验证隔离性：WebFlux 网关绝不能加载 Servlet 过滤器
                assertThat(context).doesNotHaveBean("envTagServletFilter");

                // 验证开发环境下不清洗外部传入的 X-Env-Tag
                assertThat(context).doesNotHaveBean("prodEnvTagCleanFilter");
            });
    }



    @Test
    @DisplayName("4. 全局开关关闭 (mcdull.tag.enabled=false)：能力 Bean 均不加载，只读契约 Bean 仍可用")
    void testDisabledAutoConfiguration() {
        servletContextRunner
            .withPropertyValues("mcdull.tag.enabled=false")
            .run(context -> {
                assertThat(context).doesNotHaveBean(TagAutoConfiguration.class);
                assertThat(context).doesNotHaveBean(TagProperties.class);
                assertThat(context).doesNotHaveBean("envTagContextPropagator");
                assertThat(context).doesNotHaveBean("envTagServletFilter");
                assertThat(context).doesNotHaveBean(RequestInterceptor.class);

                assertThat(context).hasSingleBean(EnvTagContext.class);
                assertThat(context.getBean(EnvTagContext.class).getTag()).isNull();
            });
    }

    @Test
    @DisplayName("5. 契约消费者在标签能力关闭时仍能启动并拿到只读上下文")
    void testContractConsumerStartsWhenCapabilityDisabled() {
        new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(TagContextAutoConfiguration.class, TagAutoConfiguration.class))
            .withUserConfiguration(ContractConsumerConfig.class)
            .withPropertyValues("mcdull.tag.enabled=false")
            .run(context -> {
                assertThat(context).hasSingleBean(ContractConsumer.class);
                assertThat(context.getBean(ContractConsumer.class).envTagContext).isNotNull();
                assertThat(context.getBean(ContractConsumer.class).envTagContext.getTag()).isNull();
            });
    }

    @Configuration(proxyBeanMethods = false)
    static class ContractConsumerConfig {

        @Bean
        ContractConsumer contractConsumer(EnvTagContext envTagContext) {
            return new ContractConsumer(envTagContext);
        }
    }

    static class ContractConsumer {
        private final EnvTagContext envTagContext;

        ContractConsumer(EnvTagContext envTagContext) {
            this.envTagContext = envTagContext;
        }
    }
}
