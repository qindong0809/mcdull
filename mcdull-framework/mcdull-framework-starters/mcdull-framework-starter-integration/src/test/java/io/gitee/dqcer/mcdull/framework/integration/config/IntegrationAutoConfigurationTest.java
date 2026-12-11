package io.gitee.dqcer.mcdull.framework.integration.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.lang.reflect.Proxy;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration starter 自动装配：常驻装配、按包扫描注册契约、缺失客户端配置快速失败。
 */
class IntegrationAutoConfigurationTest {

    private static final String TEST_PACKAGE = "io.gitee.dqcer.mcdull.framework.integration.config";

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(IntegrationAutoConfiguration.class))
            .withBean(ObjectMapper.class, ObjectMapper::new);

    @Test
    @DisplayName("1. 未声明 clients 时正常启动，配置属性可用但不注册任何客户端")
    void testNoClientsConfigured() {
        runner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(IntegrationClientProperties.class);
            assertThat(context).doesNotHaveBean("sampleIntegrationApi");
        });
    }

    @Test
    @DisplayName("2. 声明 clients 后按 base-packages 注册 @IntegrationApi 动态代理")
    void testRegistersIntegrationApiProxy() {
        runner.withPropertyValues(
                        "mcdull.integration.clients.sample.base-url=https://sample.example.com",
                        "mcdull.integration.clients.sample.auth.type=none",
                        "mcdull.integration.base-packages=" + TEST_PACKAGE)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    Object client = context.getBean("sampleIntegrationApi");
                    assertThat(Proxy.isProxyClass(client.getClass())).isTrue();
                    assertThat(client).isInstanceOf(SampleIntegrationApi.class);
                });
    }

    @Test
    @DisplayName("3. clients 存在但缺少对应客户端配置时启动期快速失败")
    void testMissingClientConfigFailsFast() {
        runner.withPropertyValues(
                        "mcdull.integration.clients.other.base-url=https://other.example.com",
                        "mcdull.integration.base-packages=" + TEST_PACKAGE)
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasStackTraceContaining("No configuration found for integration client: sample");
                });
    }

    @Test
    @DisplayName("4. 未指定扫描包且无应用主类包时不注册任何客户端")
    void testNoScanPackageRegistersNothing() {
        runner.withPropertyValues("mcdull.integration.clients.sample.base-url=https://sample.example.com")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean("sampleIntegrationApi");
                });
    }
}
