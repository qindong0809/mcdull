package io.gitee.dqcer.mcdull.system.core.web.manager;

import io.gitee.dqcer.mcdull.system.core.model.entity.FileEntity;

import java.util.Collection;

/**
 * 文件记录持久化契约。
 *
 * <p>供 UploadedObjectRecorder 实现使用，避免记录端口依赖高层 IFileService，
 * 从而在存储适配器构造期形成循环依赖。
 */
public interface IFileRecordManager {

    boolean save(FileEntity file);

    boolean updateById(FileEntity file);

    boolean removeById(FileEntity file);

    void removeByKeys(Collection<String> keys);

    FileEntity getByFileKey(String fileKey);
}
