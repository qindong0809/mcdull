package io.gitee.dqcer.mcdull.system.api.service.fallback;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.system.api.service.def.AuthApiDef;
import io.gitee.dqcer.mcdull.system.api.vo.RemoteLogonUserVO;
import lombok.extern.slf4j.Slf4j;

/**
 * 登录用户信息远程调用降级。
 * <p>
 * 类型由 {@code @RpcClient(fallback = ...)} 引用，实例由 system-starter 注册。
 *
 * @author dqcer
 */
@Slf4j
public class AuthApiFallback implements AuthApiDef {

    @Override
    public InnerResult<RemoteLogonUserVO> getLogonUserInfo(Object loginId, String loginType) {
        LogHelp.error(log, "AuthApiFallback#getLogonUserInfo");
        return InnerResult.hystrixFallBack();
    }
}
