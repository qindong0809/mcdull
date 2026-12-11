package io.gitee.dqcer.mcdull.framework.oss;

import cn.hutool.core.io.file.FileNameUtil;
import cn.hutool.core.util.StrUtil;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.io.IOException;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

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
        String prefix = command.getKeyPrefix() == null ? "" : command.getKeyPrefix();
        if (!prefix.isEmpty() && !prefix.endsWith("/")) {
            prefix = prefix + "/";
        }
        String originalFilename = command.getSource().getOriginalFilename();
        String extension = FileNameUtil.extName(originalFilename);
        String filename = UUID.randomUUID().toString().replace("-", "");
        return prefix + filename + (StrUtil.isBlank(extension) ? "" : "." + extension);
    }

    private String getDomain() {
        String domain = properties.getDomain();
        if (StrUtil.isBlank(domain)) {
            throw new IllegalStateException("Object storage domain is not configured");
        }
        return domain.endsWith("/") ? domain : domain + "/";
    }
}
