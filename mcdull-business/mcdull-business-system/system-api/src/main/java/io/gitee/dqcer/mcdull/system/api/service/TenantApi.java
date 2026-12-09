package io.gitee.dqcer.mcdull.system.api.service;

import io.gitee.dqcer.mcdull.framework.feign.rpc.RpcClient;
import io.gitee.dqcer.mcdull.system.api.constants.SystemConstant;
import io.gitee.dqcer.mcdull.system.api.service.def.TenantApiDef;
import io.gitee.dqcer.mcdull.system.api.service.fallback.TenantApiFallback;

/**
 * 租户枚举能力对外 RPC 接口。
 *
 * @author dqcer
 */
@RpcClient(value = SystemConstant.SERVICE_NAME, contextId = "TenantApi", fallback = TenantApiFallback.class)
public interface TenantApi extends TenantApiDef {
}
