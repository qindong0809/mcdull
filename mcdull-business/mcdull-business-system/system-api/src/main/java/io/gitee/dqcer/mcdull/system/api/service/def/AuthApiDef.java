package io.gitee.dqcer.mcdull.system.api.service.def;

import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.api.vo.RemoteLogonUserVO;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 *
 * @author dqcer
 * @since 2022/10/28
 */
public interface AuthApiDef {

    @PostMapping(GlobalConstant.INNER_API + GlobalConstant.SYSTEM +"/auth/logon-user")
    InnerResult<RemoteLogonUserVO> getLogonUserInfo(@RequestParam("loginId") Object loginId,
                                                    @RequestParam("loginType") String loginType);
}
