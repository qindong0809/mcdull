package io.gitee.dqcer.mcdull.framework.oss;

import cn.hutool.core.util.StrUtil;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;

/**
 * 对象存储自动配置。
 *
 * <p>统一通过 {@code AutoConfiguration.imports} 装配，不依赖业务侧组件扫描。
 */
@AutoConfiguration
@EnableConfigurationProperties(ObjectStorageProperties.class)
@Import(S3CompatibleObjectStorageAdapter.class)
public class ObjectStorageAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public S3Client s3Client(ObjectStorageProperties properties) {
        this.validate(properties);
        return S3Client.builder()
                .region(Region.of(properties.getRegion()))
                .endpointOverride(URI.create(properties.getEndpoint()))
                .credentialsProvider(this.credentialsProvider(properties))
                .serviceConfiguration(this.s3Configuration(properties))
                .build();
    }

    @Bean
    @ConditionalOnMissingBean
    public S3Presigner s3Presigner(ObjectStorageProperties properties) {
        this.validate(properties);
        return S3Presigner.builder()
                .region(Region.of(properties.getRegion()))
                .endpointOverride(URI.create(properties.getEndpoint()))
                .credentialsProvider(this.credentialsProvider(properties))
                .serviceConfiguration(this.s3Configuration(properties))
                .build();
    }

    private StaticCredentialsProvider credentialsProvider(ObjectStorageProperties properties) {
        return StaticCredentialsProvider.create(
                AwsBasicCredentials.create(properties.getAccessKey(), properties.getSecretKey()));
    }

    private S3Configuration s3Configuration(ObjectStorageProperties properties) {
        return S3Configuration.builder()
                .pathStyleAccessEnabled(properties.isPathStyleAccessEnabled())
                .build();
    }

    private void validate(ObjectStorageProperties properties) {
        if (StrUtil.isBlank(properties.getEndpoint())) {
            throw new IllegalStateException("Object storage endpoint is not configured");
        }
        if (StrUtil.isBlank(properties.getAccessKey()) || StrUtil.isBlank(properties.getSecretKey())) {
            throw new IllegalStateException("Object storage credentials are not configured");
        }
        if (StrUtil.isBlank(properties.getBucket())) {
            throw new IllegalStateException("Object storage bucket is not configured");
        }
    }
}
