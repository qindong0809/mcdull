package io.gitee.dqcer.mcdull.system.core.web.controller;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.web.basic.BasicController;
import io.gitee.dqcer.mcdull.system.core.model.dto.IdDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.StatusDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.TenantAddDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.TenantInitDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.TenantMenuSaveDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.TenantQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.TenantUpdateDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.TenantUserDTO;
import io.gitee.dqcer.mcdull.system.core.model.vo.DatasourceOptionVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.MenuTreeVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.TenantDetailVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.TenantInitProgressVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.TenantTaskVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.TenantUserVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.TenantVO;
import io.gitee.dqcer.mcdull.system.core.web.service.ITenantAuthService;
import io.gitee.dqcer.mcdull.system.core.web.service.ITenantInitService;
import io.gitee.dqcer.mcdull.system.core.web.service.ITenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * 租户管理控制器
 *
 * @author dqcer
 */
@Tag(name = "租户管理")
@RestController
@RequestMapping(GlobalConstant.ADMINISTRATOR_PATH)
public class TenantController extends BasicController {

    @Resource
    private ITenantService tenantService;
    @Resource
    private ITenantAuthService tenantAuthService;
    @Resource
    private ITenantInitService tenantInitService;

    @Operation(summary = "分页查询")
    @PostMapping("/tenant/query")
    @SaCheckEL("stpAdmin.checkPermission('platform:tenant:query')")
    public Result<PagedVO<TenantVO>> query(@RequestBody @Valid TenantQueryDTO dto) {
        return Result.success(tenantService.queryPage(dto));
    }

    @Operation(summary = "详情")
    @GetMapping("/tenant/detail")
    @SaCheckEL("stpAdmin.checkPermission('platform:tenant:query')")
    public Result<TenantDetailVO> detail(@RequestParam("id") Integer id) {
        return Result.success(tenantService.detail(id));
    }

    @Operation(summary = "新增")
    @PostMapping("/tenant/add")
    @SaCheckEL("stpAdmin.checkPermission('platform:tenant:write')")
    public Result<Boolean> add(@RequestBody @Valid TenantAddDTO dto) {
        tenantService.add(dto);
        return Result.success(true);
    }

    @Operation(summary = "更新")
    @PostMapping("/tenant/update")
    @SaCheckEL("stpAdmin.checkPermission('platform:tenant:write')")
    public Result<Boolean> update(@RequestBody @Valid TenantUpdateDTO dto) {
        tenantService.update(dto);
        return Result.success(true);
    }

    @Operation(summary = "删除")
    @PostMapping("/tenant/delete")
    @SaCheckEL("stpAdmin.checkPermission('platform:tenant:delete')")
    public Result<Boolean> delete(@RequestBody @Valid IdDTO dto) {
        tenantService.delete(dto.getId());
        return Result.success(true);
    }

    @Operation(summary = "启停")
    @PostMapping("/tenant/change-status")
    @SaCheckEL("stpAdmin.checkPermission('platform:tenant:write')")
    public Result<Boolean> changeStatus(@RequestBody @Valid StatusDTO dto) {
        tenantService.changeStatus(dto.getId(), dto.getInactive());
        return Result.success(true);
    }

    @Operation(summary = "数据源下拉")
    @GetMapping("/tenant/datasource-options")
    @SaCheckEL("stpAdmin.checkPermission('platform:tenant:query')")
    public Result<List<DatasourceOptionVO>> datasourceOptions() {
        return Result.success(tenantService.datasourceOptions());
    }

    @Operation(summary = "执行初始化")
    @PostMapping("/tenant/init")
    @SaCheckEL("stpAdmin.checkPermission('platform:tenant:init')")
    public Result<TenantTaskVO> init(@RequestBody @Valid TenantInitDTO dto, HttpServletRequest request) {
        Integer currentTenantId = tenantAuthService.currentTenantId(request);
        if (currentTenantId != null) {
            tenantAuthService.validateCurrentTenant(currentTenantId);
        }
        tenantAuthService.validateCurrentTenant(dto.getTenantId());
        return Result.success(tenantInitService.start(dto.getTenantId(), dto.getForce()));
    }

    @Operation(summary = "初始化进度订阅")
    @GetMapping(value = "/tenant/init-progress", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @SaCheckEL("stpAdmin.checkPermission('platform:tenant:init')")
    public SseEmitter initProgress(@RequestParam("taskNo") String taskNo,
                                   @RequestParam(value = "tid", required = false) String tid,
                                   @RequestHeader(value = "Last-Event-ID", required = false) String lastEventId,
                                   HttpServletRequest request) {
        Integer tenantId = tenantAuthService.currentTenantId(request);
        if (tenantId == null && tid != null && !tid.isBlank()) {
            try {
                tenantId = Integer.valueOf(tid);
            } catch (NumberFormatException ex) {
                tenantId = null;
            }
        }
        tenantAuthService.validateCurrentTenant(tenantId);
        TenantInitProgressVO snapshot = tenantInitService.snapshot(taskNo);
        if (snapshot.getTenantId() != null && !snapshot.getTenantId().equals(tenantId)) {
            throw new BusinessException("system.tenant.forbidden");
        }
        Long last = null;
        if (lastEventId != null && !lastEventId.isBlank()) {
            try {
                last = Long.valueOf(lastEventId);
            } catch (NumberFormatException ignored) {
            }
        }
        return tenantInitService.progress(taskNo, last);
    }

    @Operation(summary = "初始化快照")
    @GetMapping("/tenant/init-snapshot")
    @SaCheckEL("stpAdmin.checkPermission('platform:tenant:init')")
    public Result<TenantInitProgressVO> initSnapshot(@RequestParam("taskNo") String taskNo, HttpServletRequest request) {
        Integer tenantId = tenantAuthService.currentTenantId(request);
        if (tenantId == null) {
            throw new BusinessException("system.tenant.required");
        }
        tenantAuthService.validateCurrentTenant(tenantId);
        TenantInitProgressVO snapshot = tenantInitService.snapshot(taskNo);
        if (snapshot.getTenantId() != null && !snapshot.getTenantId().equals(tenantId)) {
            throw new BusinessException("system.tenant.forbidden");
        }
        return Result.success(snapshot);
    }

    @Operation(summary = "租户用户列表")
    @GetMapping("/tenant/user/list")
    @SaCheckEL("stpAdmin.checkPermission('platform:tenant:write')")
    public Result<List<TenantUserVO>> listUsers(@RequestParam("tenantId") Integer tenantId) {
        return Result.success(tenantAuthService.listUsers(tenantId));
    }

    @Operation(summary = "添加租户用户")
    @PostMapping("/tenant/user/add")
    @SaCheckEL("stpAdmin.checkPermission('platform:tenant:write')")
    public Result<Boolean> addUsers(@RequestBody @Valid TenantUserDTO dto) {
        tenantAuthService.addUsers(dto.getTenantId(), dto.getUserIds());
        return Result.success(true);
    }

    @Operation(summary = "移除租户用户")
    @PostMapping("/tenant/user/remove")
    @SaCheckEL("stpAdmin.checkPermission('platform:tenant:write')")
    public Result<Boolean> removeUsers(@RequestBody @Valid TenantUserDTO dto) {
        tenantAuthService.removeUsers(dto.getTenantId(), dto.getUserIds());
        return Result.success(true);
    }

    @Operation(summary = "租户菜单树")
    @GetMapping("/tenant/menu/tree")
    @SaCheckEL("stpAdmin.checkPermission('platform:tenant:write')")
    public Result<List<MenuTreeVO>> menuTree(@RequestParam("tenantId") Integer tenantId,
                                             @RequestParam(value = "applicationCode", required = false) String applicationCode) {
        return Result.success(tenantAuthService.menuTree(tenantId, applicationCode));
    }

    @Operation(summary = "保存租户菜单")
    @PostMapping("/tenant/menu/save")
    @SaCheckEL("stpAdmin.checkPermission('platform:tenant:write')")
    public Result<Boolean> saveMenus(@RequestBody @Valid TenantMenuSaveDTO dto) {
        tenantAuthService.saveMenus(dto.getTenantId(), dto.getMenuIds());
        return Result.success(true);
    }
}
