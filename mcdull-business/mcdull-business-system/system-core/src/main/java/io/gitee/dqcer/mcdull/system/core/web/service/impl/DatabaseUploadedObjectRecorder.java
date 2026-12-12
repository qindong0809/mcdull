package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.io.file.FileNameUtil;
import io.gitee.dqcer.mcdull.framework.oss.StoredObject;
import io.gitee.dqcer.mcdull.framework.oss.UploadedObjectRecorder;
import io.gitee.dqcer.mcdull.system.core.model.entity.FileEntity;
import io.gitee.dqcer.mcdull.system.core.web.manager.IFileRecordManager;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;

/**
 * 把已上传对象的元数据写入数据库。
 *
 * <p>实现对象存储上下文定义的记录端口， storage 适配器不感知文件表结构。
 */
@Service
public class DatabaseUploadedObjectRecorder implements UploadedObjectRecorder {

    @Resource
    private IFileRecordManager fileRecordManager;

    @Override
    public StoredObject record(StoredObject storedObject) {
        FileEntity file = this.toEntity(storedObject);
        fileRecordManager.save(file);
        return storedObject.withRecordId(file.getId());
    }

    @Override
    public void remove(String key) {
        FileEntity entity = fileRecordManager.getByFileKey(key);
        if (entity == null) {
            return;
        }
        fileRecordManager.removeById(entity);
    }

    @Override
    public void remove(Collection<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return;
        }
        fileRecordManager.removeByKeys(keys);
    }

    private FileEntity toEntity(StoredObject stored) {
        Map<String, Object> attributes = stored.getAttributes();
        Integer directoryNodeId = Convert.toInt(attributes.get(DIRECTORY_NODE_ID), -1);

        FileEntity entity = new FileEntity();
        entity.setFolderType(directoryNodeId);
        entity.setFileName(stored.getOriginalFilename());
        entity.setFileSize(Convert.toInt(stored.getSize(), -1));
        entity.setFileKey(stored.getKey());
        entity.setFileType(FileNameUtil.extName(stored.getOriginalFilename()));
        return entity;
    }
}
