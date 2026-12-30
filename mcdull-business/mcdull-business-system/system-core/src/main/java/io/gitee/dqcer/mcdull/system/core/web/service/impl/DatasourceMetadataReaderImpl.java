package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.gitee.dqcer.mcdull.system.core.model.entity.DatasourceEntity;
import io.gitee.dqcer.mcdull.system.core.web.mapper.DatasourceMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.DatasourceMetadataReader;
import org.springframework.stereotype.Service;

/**
 * 数据源元数据只读实现。
 *
 * @author dqcer
 */
@Service
public class DatasourceMetadataReaderImpl implements DatasourceMetadataReader {

    private final DatasourceMapper datasourceMapper;

    public DatasourceMetadataReaderImpl(DatasourceMapper datasourceMapper) {
        this.datasourceMapper = datasourceMapper;
    }

    @Override
    public DatasourceEntity getById(Integer id) {
        return datasourceMapper.selectById(id);
    }

    @Override
    public DatasourceEntity getShared() {
        return datasourceMapper.selectOne(Wrappers.<DatasourceEntity>lambdaQuery()
                .eq(DatasourceEntity::getShared, true)
                .eq(DatasourceEntity::getInactive, false)
                .eq(DatasourceEntity::getDelFlag, false)
                .last("limit 1"));
    }
}
