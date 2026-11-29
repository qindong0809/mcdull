package io.gitee.dqcer.mcdull.system.provider.web.service;

import io.gitee.dqcer.mcdull.system.provider.model.entity.DatasourceEntity;

/**
 * 数据源元数据只读端口。
 *
 * <p>供内部 API 等基础设施层直接读取数据源元数据，避免依赖包含写操作、
 * 加解密和连接测试的宽泛业务服务。</p>
 *
 * @author dqcer
 */
public interface DatasourceMetadataReader {

    DatasourceEntity getById(Integer id);
}
