package io.gitee.dqcer.mcdull.system.api.service.def;

import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.api.vo.RemoteDataSourceKeyVO;
import io.gitee.dqcer.mcdull.system.api.vo.TenantRoutingDecisionVO;
import io.gitee.dqcer.mcdull.system.api.vo.TenantTaskDataSourceVO;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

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

    /**
     * 后台任务批量取租户数据源：system 侧一次完成「租户发现 + appCode 过滤 + 数据源解析」。
     *
     * <p>调用方只传应用编码，不感知租户列表；applicationCode 为空表示不过滤。</p>
     *
     * @param applicationCode 调用方应用编码，如 workflow
     * @return 校验通过的租户数据源；调用方按返回 VO 中的 tenantId 索引
     */
    @PostMapping(GlobalConstant.INNER_API + GlobalConstant.SYSTEM + "/tenant-datasource/for-task")
    InnerResult<List<TenantTaskDataSourceVO>> getDataSourceForTasks(
            @RequestParam(value = "applicationCode", required = false) String applicationCode);

    /**
     * 内部可信通道单租户数据源解析：仅校验租户有效性并解析数据源，不做用户-租户授权。
     *
     * <p>仅供 Same-Token 认证的内部回调使用；调用方必须先通过内部信任校验。</p>
     *
     * @param tenantId 目标租户 ID
     * @return 含隔离模式与数据源的路由决策，租户无效时返回 TENANT_FORBIDDEN
     */
    @PostMapping(GlobalConstant.INNER_API + GlobalConstant.SYSTEM + "/tenant-datasource/for-internal")
    InnerResult<TenantRoutingDecisionVO> getDataSourceForInternal(@RequestParam("tenantId") Integer tenantId);
}
