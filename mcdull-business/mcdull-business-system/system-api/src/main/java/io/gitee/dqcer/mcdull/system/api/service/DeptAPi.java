package io.gitee.dqcer.mcdull.system.api.service;

import io.gitee.dqcer.mcdull.framework.feign.rpc.RpcClient;
import io.gitee.dqcer.mcdull.system.api.constants.SystemConstant;
import io.gitee.dqcer.mcdull.system.api.service.def.DeptApiDef;

/**
 * 部门服务
 *
 * @author dqcer
 * @since 2023/07/07
 */

@RpcClient(value = SystemConstant.SERVICE_NAME, contextId = "DeptApi")
public interface DeptAPi extends DeptApiDef {
}
