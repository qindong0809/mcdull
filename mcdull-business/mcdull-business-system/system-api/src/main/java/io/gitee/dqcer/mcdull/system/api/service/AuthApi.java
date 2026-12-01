package io.gitee.dqcer.mcdull.system.api.service;

import io.gitee.dqcer.mcdull.framework.feign.rpc.RpcClient;
import io.gitee.dqcer.mcdull.system.api.constants.SystemConstant;
import io.gitee.dqcer.mcdull.system.api.service.def.AuthApiDef;
import io.gitee.dqcer.mcdull.system.api.service.fallback.AuthApiFallback;

@RpcClient(value = SystemConstant.SERVICE_NAME, contextId = "AuthApi", fallback = AuthApiFallback.class)
public interface AuthApi extends AuthApiDef {
}
