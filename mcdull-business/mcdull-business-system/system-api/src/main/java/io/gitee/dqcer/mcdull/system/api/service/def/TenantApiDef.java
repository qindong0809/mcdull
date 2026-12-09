package io.gitee.dqcer.mcdull.system.api.service.def;

import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.api.vo.EnabledTenantVO;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.List;

/**
 * 租户枚举契约：供后台任务枚举初始化成功的可用租户。
 *
 * @author dqcer
 */
public interface TenantApiDef {

    @PostMapping(GlobalConstant.INNER_API + GlobalConstant.SYSTEM + "/tenant/enabled-list")
    InnerResult<List<EnabledTenantVO>> listEnabled();
}
