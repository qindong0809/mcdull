package io.gitee.dqcer.mcdull.framework.oss;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectsResponse;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.util.Collection;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

    @Test
    @DisplayName("4. 对象键前缀中的空路径段被规范化，避免 RustFS 拒绝")
    void testBuildKeyNormalizesEmptySegments() {
        S3CompatibleObjectStorageAdapter adapter = new S3CompatibleObjectStorageAdapter();
        ObjectUploadCommand command = new ObjectUploadCommand(
                new MockMultipartFile("file", "backup.sql.zip", "application/zip", new byte[]{1}),
                "public//2026-12/",
                0);

        String key = ReflectionTestUtils.invokeMethod(adapter, "buildKey", command);

        assertThat(key).startsWith("public/2026-12/").endsWith(".zip");
        assertThat(key).doesNotContain("//");
    }

    @Test
    @DisplayName("5. 批量删除按 1000 个 key 分片")
    void testDeleteByKeysChunksRequests() {
        S3Client s3Client = mock(S3Client.class);
        UploadedObjectRecorder recorder = mock(UploadedObjectRecorder.class);
        S3CompatibleObjectStorageAdapter adapter = this.adapter(s3Client, recorder);
        when(s3Client.deleteObjects(any(DeleteObjectsRequest.class)))
                .thenReturn(DeleteObjectsResponse.builder().build());
        List<String> keys = IntStream.range(0, 1001).mapToObj(i -> "key-" + i).toList();

        adapter.deleteByKeys(keys);

        ArgumentCaptor<DeleteObjectsRequest> requestCaptor = ArgumentCaptor.forClass(DeleteObjectsRequest.class);
        verify(s3Client, times(2)).deleteObjects(requestCaptor.capture());
        assertThat(requestCaptor.getAllValues().get(0).delete().objects()).hasSize(1000);
        assertThat(requestCaptor.getAllValues().get(1).delete().objects()).hasSize(1);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<String>> keyCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(recorder, times(2)).remove(keyCaptor.capture());
        assertThat(keyCaptor.getAllValues().get(0)).hasSize(1000);
        assertThat(keyCaptor.getAllValues().get(1)).hasSize(1);
    }

    @Test
    @DisplayName("6. 批量删除部分失败时只清理成功项的记录")
    void testDeleteByKeysSkipsFailedKeys() {
        S3Client s3Client = mock(S3Client.class);
        UploadedObjectRecorder recorder = mock(UploadedObjectRecorder.class);
        S3CompatibleObjectStorageAdapter adapter = this.adapter(s3Client, recorder);
        when(s3Client.deleteObjects(any(DeleteObjectsRequest.class)))
                .thenReturn(DeleteObjectsResponse.builder()
                        .errors(software.amazon.awssdk.services.s3.model.S3Error.builder().key("failed").build())
                        .build());

        assertThatThrownBy(() -> adapter.deleteByKeys(List.of("failed", "success")))
                .isInstanceOf(ObjectStorageException.class);

        verify(recorder).remove(List.of("success"));
    }

    private S3CompatibleObjectStorageAdapter adapter(S3Client s3Client, UploadedObjectRecorder recorder) {
        S3CompatibleObjectStorageAdapter adapter = new S3CompatibleObjectStorageAdapter();
        ObjectStorageProperties properties = new ObjectStorageProperties();
        properties.setBucket("mcdull");
        ReflectionTestUtils.setField(adapter, "s3Client", s3Client);
        ReflectionTestUtils.setField(adapter, "properties", properties);
        ReflectionTestUtils.setField(adapter, "uploadedObjectRecorder", recorder);
        return adapter;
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
