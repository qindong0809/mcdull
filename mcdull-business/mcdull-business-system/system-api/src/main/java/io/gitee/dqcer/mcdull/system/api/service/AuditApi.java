package io.gitee.dqcer.mcdull.system.api.service;

import io.gitee.dqcer.mcdull.framework.feign.rpc.RpcClient;
import io.gitee.dqcer.mcdull.system.api.constants.SystemConstant;
import io.gitee.dqcer.mcdull.system.api.service.def.AuditApiDef;
import io.gitee.dqcer.mcdull.system.api.service.fallback.AuditApiFallback;

/**
 * 审计能力对外 RPC 接口
 *
 * @author dqcer
 */
@RpcClient(value = SystemConstant.SERVICE_NAME, contextId = "AuditApi", fallback = AuditApiFallback.class)
public interface AuditApi extends AuditApiDef {
}
