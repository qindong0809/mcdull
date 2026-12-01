package io.gitee.dqcer.mcdull.system.api.service;

import io.gitee.dqcer.mcdull.framework.feign.rpc.RpcClient;
import io.gitee.dqcer.mcdull.system.api.constants.SystemConstant;
import io.gitee.dqcer.mcdull.system.api.service.def.TenantDataSourceApiDef;
import io.gitee.dqcer.mcdull.system.api.service.fallback.TenantDataSourceApiFallback;

/**
 * 租户数据源能力对外 RPC 接口。
 *
 * @author dqcer
 */
@RpcClient(value = SystemConstant.SERVICE_NAME, contextId = "TenantDataSourceApi", fallback = TenantDataSourceApiFallback.class)
public interface TenantDataSourceApi extends TenantDataSourceApiDef {
}
