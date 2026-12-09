package io.gitee.dqcer.mcdull.system.core.web.def;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.api.service.TenantApi;
import io.gitee.dqcer.mcdull.system.api.vo.EnabledTenantVO;
import io.gitee.dqcer.mcdull.system.core.web.service.ITenantService;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Primary;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 租户枚举内部接口实现。
 *
 * <p>Entry 层只做适配，租户过滤规则由 Service 层承载。</p>
 *
 * @author dqcer
 */
@Primary
@RestController
public class TenantApiImpl implements TenantApi {

    @Resource
    private ITenantService tenantService;

    @Override
    public InnerResult<List<EnabledTenantVO>> listEnabled() {
        return InnerResult.success(tenantService.listEnabled());
    }
}
