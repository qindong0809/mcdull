package io.gitee.dqcer.mcdull.system.core.web.controller;

import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.web.basic.BasicController;
import io.gitee.dqcer.mcdull.system.core.model.vo.PortalOverviewVO;
import io.gitee.dqcer.mcdull.system.core.web.service.IPortalService;
import io.gitee.dqcer.mcdull.system.core.web.service.ITenantAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

/**
 * 门户聚合控制器
 *
 * @author dqcer
 */
@Tag(name = "门户")
@RestController
public class PortalController extends BasicController {

    @Resource
    private IPortalService portalService;
    @Resource
    private ITenantAuthService tenantAuthService;

    @Operation(summary = "首屏聚合数据")
    @GetMapping("/portal/overview")
    public Result<PortalOverviewVO> overview(HttpServletRequest request) {
        Integer tenantId = tenantAuthService.currentTenantId(request);
        if (tenantId == null) {
            // 会话未写入 tid（如直接调接口、登录上下文未初始化）时，按用户唯一授权租户兜底，
            // 避免门户退化为仅平台工具卡片
            Integer userId = UserContextHolder.userId();
            if (userId != null) {
                Set<Integer> authorized = tenantAuthService.authorizedTenantIds(userId);
                if (authorized.size() == 1) {
                    tenantId = authorized.iterator().next();
                }
            }
        }
        if (tenantId != null) {
            tenantAuthService.validateCurrentTenant(tenantId);
        }
        return Result.success(portalService.overview(tenantId));
    }
}
