package io.gitee.dqcer.mcdull.system.core.web.controller;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.vo.LabelValueVO;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.web.basic.BasicController;
import io.gitee.dqcer.mcdull.system.core.model.dto.MenuAddDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.MenuListDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.MenuUpdateDTO;
import io.gitee.dqcer.mcdull.system.core.model.vo.MenuTreeVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.MenuVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.RoleMenuTreeVO;
import io.gitee.dqcer.mcdull.system.core.web.service.IMenuService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * 菜单控制器
 *
 * @author dqcer
 * @since 2022/12/26
 */
@Tag(name = "菜单管理")
@RestController
@RequestMapping({"", GlobalConstant.ADMINISTRATOR_PATH})
public class MenuController extends BasicController {

    @Resource
    private IMenuService menuService;

    @Operation(summary = "列表")
    @GetMapping("/menu/list")
    public Result<List<MenuVO>> list(@Validated MenuListDTO dto) {
        return Result.success(menuService.list(dto));
    }

    @Operation(summary = "查询菜单树")
    @GetMapping("/menu/tree")
    public Result<List<MenuTreeVO>> queryMenuTree(@RequestParam("onlyMenu") Boolean onlyMenu,
                                                   @RequestParam(value = "applicationCode", required = false) String applicationCode) {
        return Result.success(menuService.queryMenuTree(onlyMenu, applicationCode));
    }

    @Operation(summary = "添加菜单")
    @PostMapping("/menu/add")
    @SaCheckEL("stp.hasPermission('platform:menu:write') or stpAdmin.hasPermission('platform:menu:write')")
    public Result<Boolean> addMenu(@RequestBody @Valid MenuAddDTO dto) {
        menuService.insert(dto);
        return Result.success(true);
    }

    @Operation(summary = "更新菜单")
    @PostMapping("/menu/update")
    @SaCheckEL("stp.hasPermission('platform:menu:write') or stpAdmin.hasPermission('platform:menu:write')")
    public Result<Boolean> updateMenu(@RequestBody @Valid MenuUpdateDTO dto) {
        menuService.update(dto);
        return Result.success(true);
    }
    @Operation(summary = "获取角色关联菜单权限")
    @GetMapping("/menu/{roleId}/tree")
    public Result<RoleMenuTreeVO> getTreeRoleId(@PathVariable(value = "roleId") Integer roleId) {
        return Result.success(menuService.getTreeRoleId(roleId));
    }

    @Operation(summary = "批量删除")
    @GetMapping("/menu/batchDelete")
    @SaCheckEL("stp.hasPermission('platform:menu:write') or stpAdmin.hasPermission('platform:menu:write')")
    public Result<Boolean> batchDeleteMenu(@RequestParam("menuIdList") List<Integer> menuIdList) {
        menuService.delete(menuIdList);
        return Result.success(true);
    }

    @Operation(summary = "导出数据")
    @SaCheckEL("stp.hasPermission('platform:menu:export') or stpAdmin.hasPermission('platform:menu:export')")
    @PostMapping(value = "/menu/record-export", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public void exportData(@Validated MenuListDTO dto) {
        super.locker(null, () -> menuService.exportData(dto));
    }

    @Operation(summary = "导入数据")
    @SaCheckEL("stp.hasPermission('platform:menu:export') or stpAdmin.hasPermission('platform:menu:export')")
    @PostMapping("/menu/record-import")
    public Result<Boolean> importMenu(@RequestParam("file") MultipartFile file) {
        return Result.success(super.locker(null, () -> {
            try {
                return menuService.importMenu(file);
            } catch (IOException e) {
                throw new BusinessException(e);
            }
        }));
    }

    @Operation(summary = "下拉选项")
    @GetMapping("/menu/dropdown-options")
    public Result<List<LabelValueVO<String, String>>> getDropdownOptions(
            @RequestParam(value = "applicationCode", required = false) String applicationCode) {
        return Result.success(menuService.getDropdownOptions(applicationCode));
    }
}
