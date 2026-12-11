package io.gitee.dqcer.mcdull.framework.oss;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 已存储对象。
 *
 * <p>表达对象存储完成后的事实，不携带任何具体 SDK 类型。
 */
public final class StoredObject {

    private final String key;
    private final String accessUrl;
    private final long size;
    private final String contentType;
    private final String originalFilename;
    private final Integer recordId;
    private final Map<String, Object> attributes;

    public StoredObject(String key, String accessUrl, long size, String contentType,
                        String originalFilename, Integer recordId, Map<String, Object> attributes) {
        this.key = key;
        this.accessUrl = accessUrl;
        this.size = size;
        this.contentType = contentType;
        this.originalFilename = originalFilename;
        this.recordId = recordId;
        this.attributes = attributes == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new HashMap<>(attributes));
    }

    public StoredObject withRecordId(Integer recordId) {
        return new StoredObject(key, accessUrl, size, contentType, originalFilename, recordId, attributes);
    }

    public String getKey() {
        return key;
    }

    public String getAccessUrl() {
        return accessUrl;
    }

    public long getSize() {
        return size;
    }

    public String getContentType() {
        return contentType;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public Integer getRecordId() {
        return recordId;
    }

    public Map<String, Object> getAttributes() {
        return attributes;
    }
}
