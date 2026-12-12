package io.gitee.dqcer.mcdull.system.core.web.manager.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.gitee.dqcer.mcdull.system.core.model.entity.FileEntity;
import io.gitee.dqcer.mcdull.system.core.web.manager.IFileRecordManager;
import io.gitee.dqcer.mcdull.system.core.web.mapper.FileMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * 文件记录持久化实现。
 */
@Service
public class FileRecordManagerImpl implements IFileRecordManager {

    @Resource
    private FileMapper fileMapper;

    @Override
    public boolean save(FileEntity file) {
        return fileMapper.insert(file) > 0;
    }

    @Override
    public boolean updateById(FileEntity file) {
        return fileMapper.updateById(file) > 0;
    }

    @Override
    public boolean removeById(FileEntity file) {
        if (file == null || file.getId() == null) {
            return false;
        }
        return fileMapper.deleteById(file.getId()) > 0;
    }

    @Override
    public void removeByKeys(Collection<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return;
        }
        List<String> keyList = keys.stream()
                .filter(StrUtil::isNotBlank)
                .distinct()
                .toList();
        // 控制 IN 占位符数量，避免大批量时超出数据库限制
        for (int from = 0; from < keyList.size(); from += 500) {
            List<String> batch = keyList.subList(from, Math.min(from + 500, keyList.size()));
            fileMapper.delete(Wrappers.lambdaQuery(FileEntity.class)
                    .in(FileEntity::getFileKey, batch));
        }
    }

    @Override
    public FileEntity getByFileKey(String fileKey) {
        if (StrUtil.isBlank(fileKey)) {
            return null;
        }
        return fileMapper.selectOne(Wrappers.lambdaQuery(FileEntity.class)
                .eq(FileEntity::getFileKey, fileKey));
    }
}
