package io.gitee.dqcer.mcdull.system.api.crypto;

/**
 * 数据源 AES 密钥来源。
 *
 * <p>由组装方按服务角色提供实现，避免加解密组件直接依赖远程 API：
 * system-core 提供本地来源，system-starter 提供远程来源。</p>
 *
 * @author dqcer
 */
public interface DataSourceKeyProvider {

    DataSourceKey load();
}
