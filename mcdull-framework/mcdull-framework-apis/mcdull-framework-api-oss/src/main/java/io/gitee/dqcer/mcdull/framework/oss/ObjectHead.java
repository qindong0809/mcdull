package io.gitee.dqcer.mcdull.framework.oss;

/**
 * 对象元数据，用于预览/解压前做容量与类型判断，避免全量读取对象内容。
 */
public final class ObjectHead {

    private final String contentType;
    private final long size;
    private final String eTag;

    public ObjectHead(String contentType, long size, String eTag) {
        this.contentType = contentType;
        this.size = size;
        this.eTag = eTag;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSize() {
        return size;
    }

    public String getETag() {
        return eTag;
    }
}
