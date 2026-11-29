package io.gitee.dqcer.mcdull.system.provider.web.service.impl;

import io.gitee.dqcer.mcdull.system.provider.model.entity.DatasourceEntity;
import io.gitee.dqcer.mcdull.system.provider.web.mapper.DatasourceMapper;
import io.gitee.dqcer.mcdull.system.provider.web.service.DatasourceMetadataReader;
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
}
