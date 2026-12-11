package io.gitee.dqcer.mcdull.framework.oss;

/**
 * 对象内容。
 */
public final class ObjectContent {

    private final byte[] bytes;
    private final String contentType;
    private final long size;

    public ObjectContent(byte[] bytes, String contentType, long size) {
        this.bytes = bytes;
        this.contentType = contentType;
        this.size = size;
    }

    public byte[] bytes() {
        return bytes;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSize() {
        return size;
    }
}
