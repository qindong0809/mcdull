package io.gitee.dqcer.mcdull.framework.oss;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 对象存储自动装配：Bean 注册、未配置时快速失败、公开访问模式下 URL 与 key 互转。
 */
class ObjectStorageAutoConfigurationTest {

    private static final String DOMAIN = "https://cdn.mcdull.test/";

    @Test
    @DisplayName("1. 自动装配 ObjectStoragePort、S3Client 与 S3Presigner")
    void testBeansRegistered() {
        runner(validProperties()).run(context -> {
            assertThat(context).hasSingleBean(ObjectStoragePort.class);
            assertThat(context.getBean(ObjectStoragePort.class)).isInstanceOf(S3CompatibleObjectStorageAdapter.class);
            assertThat(context).hasSingleBean(S3Client.class);
            assertThat(context).hasSingleBean(S3Presigner.class);
            assertThat(context).hasSingleBean(ObjectStorageProperties.class);
        });
    }

    @Test
    @DisplayName("2. 未配置 endpoint 时快速失败")
    void testMissingEndpointFailsFast() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(ObjectStorageAutoConfiguration.class))
                .withPropertyValues(
                        "mcdull.object-storage.access-key=test",
                        "mcdull.object-storage.secret-key=test",
                        "mcdull.object-storage.bucket=mcdull")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure().getCause())
                            .hasMessageContaining("Object storage endpoint is not configured");
                });
    }

    @Test
    @DisplayName("3. 公开访问模式下 URL 与 key 互转正确")
    void testUrlAndKeyConversion() {
        runner(validProperties()).run(context -> {
            ObjectStoragePort storage = context.getBean(ObjectStoragePort.class);
            assertThat(storage.toAccessUrl("a.png")).isEqualTo(DOMAIN + "a.png");
            assertThat(storage.parseObjectKey(DOMAIN + "a.png")).isEqualTo("a.png");
        });
    }

    private ApplicationContextRunner runner(String[] properties) {
        return new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(ObjectStorageAutoConfiguration.class))
                .withPropertyValues(properties);
    }

    private String[] validProperties() {
        return new String[]{
                "mcdull.object-storage.endpoint=http://localhost:9000",
                "mcdull.object-storage.access-key=test",
                "mcdull.object-storage.secret-key=test",
                "mcdull.object-storage.bucket=mcdull",
                "mcdull.object-storage.domain=" + DOMAIN
        };
    }
}
