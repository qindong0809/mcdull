package io.gitee.dqcer.mcdull.system.facade.service.def;

import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.facade.vo.RemoteDataSourceKeyVO;
import io.gitee.dqcer.mcdull.system.facade.vo.TenantRoutingDecisionVO;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 租户数据源契约定义：路由决策 + 密钥下发。
 *
 * @author dqcer
 */
public interface TenantDataSourceApiDef {

    @PostMapping(GlobalConstant.INNER_API + GlobalConstant.SYSTEM + "/tenant-datasource/routing")
    InnerResult<TenantRoutingDecisionVO> getDataSourceRouting(
            @RequestParam("userId") String userId,
            @RequestParam("tenantId") Integer tenantId,
            @RequestParam(value = "administratorFlag", required = false) Boolean administratorFlag);

    /**
     * 数据源 AES 密钥下发：启动期一次性拉取，响应不打印日志、不落 Redis、不落盘。
     */
    @PostMapping(GlobalConstant.INNER_API + GlobalConstant.SYSTEM + "/tenant-datasource/key")
    InnerResult<RemoteDataSourceKeyVO> getDataSourceKey();
}
