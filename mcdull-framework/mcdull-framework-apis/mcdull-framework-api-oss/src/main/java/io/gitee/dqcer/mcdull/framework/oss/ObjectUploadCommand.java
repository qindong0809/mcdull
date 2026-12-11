package io.gitee.dqcer.mcdull.framework.oss;

import org.springframework.web.multipart.MultipartFile;

/**
 * 上传对象命令。
 */
public final class ObjectUploadCommand {

    private final MultipartFile source;
    private final String keyPrefix;
    private final Integer directoryNodeId;

    public ObjectUploadCommand(MultipartFile source, String keyPrefix, Integer directoryNodeId) {
        this.source = source;
        this.keyPrefix = keyPrefix;
        this.directoryNodeId = directoryNodeId;
    }

    public MultipartFile getSource() {
        return source;
    }

    public String getKeyPrefix() {
        return keyPrefix;
    }

    public Integer getDirectoryNodeId() {
        return directoryNodeId;
    }
}
