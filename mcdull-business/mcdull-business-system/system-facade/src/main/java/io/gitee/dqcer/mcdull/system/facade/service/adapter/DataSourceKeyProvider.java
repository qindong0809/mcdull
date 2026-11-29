package io.gitee.dqcer.mcdull.system.facade.service.adapter;

/**
 * 数据源 AES 密钥来源。
 *
 * <p>由各服务按角色显式装配，避免加解密组件直接依赖远程 API。</p>
 *
 * @author dqcer
 */
public interface DataSourceKeyProvider {

    DataSourceKey load();
}
