package io.gitee.dqcer.mcdull.system.api.service;

import io.gitee.dqcer.mcdull.framework.feign.rpc.RpcClient;
import io.gitee.dqcer.mcdull.system.api.constants.SystemConstant;
import io.gitee.dqcer.mcdull.system.api.service.def.PlatformDatasourceApiDef;
import io.gitee.dqcer.mcdull.system.api.service.fallback.PlatformDatasourceApiFallback;

/**
 * 平台级数据源能力对外 RPC 接口。
 *
 * @author dqcer
 */
@RpcClient(value = SystemConstant.SERVICE_NAME, contextId = "PlatformDatasourceApi", fallback = PlatformDatasourceApiFallback.class)
public interface PlatformDatasourceApi extends PlatformDatasourceApiDef {
}
