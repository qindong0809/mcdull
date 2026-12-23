package io.gitee.dqcer.mcdull.system.api.service;

import io.gitee.dqcer.mcdull.framework.feign.rpc.RpcClient;
import io.gitee.dqcer.mcdull.system.api.service.def.StationMessageApiDef;
import io.gitee.dqcer.mcdull.system.api.constants.SystemConstant;

/**
 * 站内信远程 Feign 客户端。
 */
@RpcClient(value = SystemConstant.SERVICE_NAME, contextId = "StationMessageApi")
public interface StationMessageApi extends StationMessageApiDef {
}
