package io.gitee.dqcer.mcdull.framework.oss;

/**
 * 对象存储访问异常。
 */
public class ObjectStorageException extends RuntimeException {

    public ObjectStorageException(String message) {
        super(message);
    }

    public ObjectStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
