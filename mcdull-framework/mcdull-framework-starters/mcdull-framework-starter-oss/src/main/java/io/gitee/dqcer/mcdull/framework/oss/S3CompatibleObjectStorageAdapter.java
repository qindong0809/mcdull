package io.gitee.dqcer.mcdull.framework.oss;

import cn.hutool.core.io.file.FileNameUtil;
import cn.hutool.core.util.StrUtil;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectsResponse;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 基于 S3 兼容协议的存储适配器。
 *
 * <p>RustFS 通过 S3 API 访问，因此这里只依赖 AWS SDK 的 S3 客户端。
 * 业务侧通过 {@link ObjectStoragePort} 使用它，不感知具体后端。
 */
public class S3CompatibleObjectStorageAdapter implements ObjectStoragePort {

    @Resource
    private S3Client s3Client;

    @Resource
    private S3Presigner s3Presigner;

    @Resource
    private ObjectStorageProperties properties;

    @Autowired(required = false)
    private UploadedObjectRecorder uploadedObjectRecorder;

    @Override
    public StoredObject upload(ObjectUploadCommand command) {
        String key = this.buildKey(command);
        try {
            s3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(properties.getBucket())
                            .key(key)
                            .contentType(command.getSource().getContentType())
                            .contentLength(command.getSource().getSize())
                            .build(),
                    RequestBody.fromInputStream(command.getSource().getInputStream(), command.getSource().getSize()));
        } catch (IOException e) {
            throw new ObjectStorageException("Failed to read upload source", e);
        }

        Map<String, Object> attributes = new HashMap<>();
        attributes.put(UploadedObjectRecorder.DIRECTORY_NODE_ID, command.getDirectoryNodeId());
        StoredObject stored = new StoredObject(
                key,
                this.toAccessUrl(key),
                command.getSource().getSize(),
                command.getSource().getContentType(),
                command.getSource().getOriginalFilename(),
                null,
                attributes);

        if (uploadedObjectRecorder == null) {
            return stored;
        }
        return uploadedObjectRecorder.record(stored);
    }

    @Override
    public ObjectContent download(String accessUrl) {
        return this.downloadByKey(this.parseObjectKey(accessUrl));
    }

    @Override
    public ObjectContent downloadByKey(String key) {
        ResponseBytes<GetObjectResponse> response = s3Client.getObjectAsBytes(
                GetObjectRequest.builder().bucket(properties.getBucket()).key(key).build());
        GetObjectResponse metadata = response.response();
        return new ObjectContent(response.asByteArray(), metadata.contentType(), metadata.contentLength());
    }

    @Override
    public InputStream downloadStreamByKey(String key) {
        ResponseInputStream<GetObjectResponse> stream = s3Client.getObject(
                GetObjectRequest.builder().bucket(properties.getBucket()).key(key).build());
        return stream;
    }

    @Override
    public ObjectHead headByKey(String key) {
        HeadObjectResponse response = s3Client.headObject(
                HeadObjectRequest.builder().bucket(properties.getBucket()).key(key).build());
        return new ObjectHead(response.contentType(), response.contentLength(), response.eTag());
    }

    @Override
    public void delete(String accessUrl) {
        this.deleteByKey(this.parseObjectKey(accessUrl));
    }

    @Override
    public void deleteByKey(String key) {
        s3Client.deleteObject(DeleteObjectRequest.builder().bucket(properties.getBucket()).key(key).build());
        if (uploadedObjectRecorder != null) {
            uploadedObjectRecorder.remove(key);
        }
    }

    @Override
    public void deleteByKeys(Collection<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return;
        }
        List<String> uniqueKeys = keys.stream()
                .filter(StrUtil::isNotBlank)
                .distinct()
                .toList();
        if (uniqueKeys.isEmpty()) {
            return;
        }
        // S3 DeleteObjects 单次最多 1000 个 key；一批失败不阻断后续批次
        Set<String> failedKeys = new LinkedHashSet<>();
        for (int from = 0; from < uniqueKeys.size(); from += 1000) {
            failedKeys.addAll(this.deleteBatch(uniqueKeys.subList(from, Math.min(from + 1000, uniqueKeys.size()))));
        }
        if (!failedKeys.isEmpty()) {
            throw new ObjectStorageException("Failed to delete objects: " + failedKeys);
        }
    }

    private Set<String> deleteBatch(List<String> batch) {
        List<ObjectIdentifier> objects = batch.stream()
                .map(key -> ObjectIdentifier.builder().key(key).build())
                .toList();
        DeleteObjectsResponse response = s3Client.deleteObjects(
                DeleteObjectsRequest.builder()
                        .bucket(properties.getBucket())
                        .delete(Delete.builder().objects(objects).quiet(true).build())
                        .build());

        Set<String> failedKeys = response.errors() == null
                ? Set.of()
                : response.errors().stream()
                        .map(software.amazon.awssdk.services.s3.model.S3Error::key)
                        .filter(StrUtil::isNotBlank)
                        .collect(Collectors.toSet());

        // 只清理对象真正删除成功的记录，避免留下“记录没了但对象还在”
        List<String> deletedKeys = batch.stream()
                .filter(key -> !failedKeys.contains(key))
                .toList();
        if (uploadedObjectRecorder != null && !deletedKeys.isEmpty()) {
            uploadedObjectRecorder.remove(deletedKeys);
        }
        return failedKeys;
    }

    @Override
    public String toAccessUrl(String key) {
        if (properties.getAccessMode() == ObjectStorageProperties.AccessModeEnum.PRESIGNED) {
            PresignedGetObjectRequest presigned = s3Presigner.presignGetObject(
                    GetObjectPresignRequest.builder()
                            .signatureDuration(properties.getPresignExpire())
                            .getObjectRequest(
                                    GetObjectRequest.builder().bucket(properties.getBucket()).key(key).build())
                            .build());
            return presigned.url().toString();
        }
        return this.getDomain() + key;
    }

    @Override
    public String parseObjectKey(String accessUrl) {
        if (properties.getAccessMode() == ObjectStorageProperties.AccessModeEnum.PRESIGNED) {
            String path = URI.create(accessUrl).getPath();
            String bucketPrefix = "/" + properties.getBucket() + "/";
            if (path.startsWith(bucketPrefix)) {
                return path.substring(bucketPrefix.length());
            }
            return StrUtil.removePrefix(path, "/");
        }
        String domain = this.getDomain();
        if (!accessUrl.startsWith(domain)) {
            throw new ObjectStorageException("Access URL does not match configured domain");
        }
        return StrUtil.subAfter(accessUrl, domain, true);
    }

    private String buildKey(ObjectUploadCommand command) {
        String prefix = this.normalizePrefix(command.getKeyPrefix());
        String originalFilename = command.getSource().getOriginalFilename();
        String extension = FileNameUtil.extName(originalFilename);
        String filename = UUID.randomUUID().toString().replace("-", "");
        return prefix + filename + (StrUtil.isBlank(extension) ? "" : "." + extension);
    }

    /**
     * S3 兼容存储（如 RustFS）会把 key 映射为文件路径，空路径段或 . / .. 段会被拒绝。
     * 目录层级来自业务文件夹名称，可能为空，因此统一在这里规范化。
     */
    private String normalizePrefix(String prefix) {
        if (StrUtil.isBlank(prefix)) {
            return "";
        }
        String normalized = StrUtil.split(prefix, StrUtil.SLASH).stream()
                .filter(StrUtil::isNotBlank)
                .filter(segment -> !".".equals(segment) && !"..".equals(segment))
                .collect(Collectors.joining(StrUtil.SLASH));
        return normalized.isEmpty() ? "" : normalized + StrUtil.SLASH;
    }

    private String getDomain() {
        String domain = properties.getDomain();
        if (StrUtil.isBlank(domain)) {
            throw new IllegalStateException("Object storage domain is not configured");
        }
        return domain.endsWith("/") ? domain : domain + "/";
    }
}
