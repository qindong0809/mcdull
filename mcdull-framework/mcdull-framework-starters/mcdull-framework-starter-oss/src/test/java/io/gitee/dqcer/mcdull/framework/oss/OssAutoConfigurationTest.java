package io.gitee.dqcer.mcdull.framework.oss;

import org.dromara.x.file.storage.core.FileStorageService;
import org.dromara.x.file.storage.spring.SpringFileStorageProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

/**
 * OSS 自动装配：Bean 注册、未配置存储时快速失败、local-plus 域名拼接。
 */
class OssAutoConfigurationTest {

    private static final String DOMAIN = "https://cdn.mcdull.test/";

    @Test
    @DisplayName("1. 自动装配 OssService")
    void testOssServiceRegistered() {
        runner(new SpringFileStorageProperties()).run(context -> {
            assertThat(context).hasSingleBean(OssService.class);
            assertThat(context.getBean(OssService.class)).isInstanceOf(OssServiceImpl.class);
        });
    }

    @Test
    @DisplayName("2. 未配置 local-plus 时快速失败，不返回错误 URL")
    void testMissingLocalPlusFailsFast() {
        runner(new SpringFileStorageProperties()).run(context -> {
            OssService oss = context.getBean(OssService.class);
            assertThatThrownBy(() -> oss.getKey("a.png"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Local storage is not configured");
        });
    }

    @Test
    @DisplayName("3. 配置 local-plus 后 URL 与 key 互转正确")
    void testUrlAndKeyConversion() {
        SpringFileStorageProperties properties = new SpringFileStorageProperties();
        SpringFileStorageProperties.SpringLocalPlusConfig localPlus =
                new SpringFileStorageProperties.SpringLocalPlusConfig();
        localPlus.setDomain(DOMAIN);
        properties.setLocalPlus(List.of(localPlus));

        runner(properties).run(context -> {
            OssService oss = context.getBean(OssService.class);
            assertThat(oss.getUrl("a.png")).isEqualTo(DOMAIN + "a.png");
            assertThat(oss.getKey(DOMAIN + "a.png")).isEqualTo("a.png");
        });
    }

    private ApplicationContextRunner runner(SpringFileStorageProperties properties) {
        return new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(OssAutoConfiguration.class))
                .withInitializer(context -> {
                    context.getBeanFactory().registerSingleton("fileStorageService", mock(FileStorageService.class));
                    context.getBeanFactory().registerSingleton("springFileStorageProperties", properties);
                });
    }
}
