package io.gitee.dqcer.mcdull.system.api.service;

import io.gitee.dqcer.mcdull.framework.feign.rpc.RpcClient;
import io.gitee.dqcer.mcdull.system.api.constants.SystemConstant;
import io.gitee.dqcer.mcdull.system.api.service.def.ConfigApiDef;
import io.gitee.dqcer.mcdull.system.api.service.fallback.ConfigApiFallback;

/**
 * 配置能力对外 RPC 接口
 *
 * @author dqcer
 * @since 2026-11-20
 */
@RpcClient(value = SystemConstant.SERVICE_NAME, contextId = "ConfigApi", fallback = ConfigApiFallback.class)
public interface ConfigApi extends ConfigApiDef {
}
