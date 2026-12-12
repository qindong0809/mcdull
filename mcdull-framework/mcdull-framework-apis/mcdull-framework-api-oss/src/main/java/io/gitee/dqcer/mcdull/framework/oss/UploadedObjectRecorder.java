package io.gitee.dqcer.mcdull.framework.oss;

import java.util.Collection;

/**
 * 已上传对象记录端口。
 *
 * <p>由业务侧实现，负责把对象元数据写入文件记录聚合，存储适配器不感知业务表结构。
 */
public interface UploadedObjectRecorder {

    String DIRECTORY_NODE_ID = "directoryNodeId";

    /**
     * 记录已上传对象，并回填业务记录 ID。
     */
    StoredObject record(StoredObject storedObject);

    /**
     * 按对象 key 移除文件记录。
     */
    void remove(String key);

    /**
     * 按对象 key 批量移除文件记录。
     */
    void remove(Collection<String> keys);
}
