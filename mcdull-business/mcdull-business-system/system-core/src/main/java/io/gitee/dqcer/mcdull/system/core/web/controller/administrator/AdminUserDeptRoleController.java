package io.gitee.dqcer.mcdull.system.core.web.controller.administrator;

import cn.hutool.core.lang.Dict;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.web.basic.BasicController;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.RoleSaveDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.UserSaveDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.administrator.AdminRoleEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.AdminRoleVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.AdminUserSimpleVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.AdminUserVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.RolePermissionVO;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminRoleService;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 后台管理：用户、角色与菜单。
 *
 * <p>该体系独立于业务端 sys_* 用户体系，仅使用 administrator_user、
 * administrator_role、administrator_user_role、administrator_role_menu、administrator_menu 五张表。</p>
 */
@RestController
@RequestMapping(GlobalConstant.ADMINISTRATOR_PATH)
@Tag(name = "Administrator")
public class AdminUserDeptRoleController extends BasicController {

    @Resource
    private IAdminUserService adminUserService;
    @Resource
    private IAdminRoleService adminRoleService;

    @Operation(summary = "用户列表")
    @GetMapping("system/user")
    public Result<Dict> getUserList(@RequestParam(name = "page") Integer pageNum,
                                    @RequestParam(name = "size") Integer pageSize,
                                    @RequestParam(name = "keyword", required = false) String keyword,
                                    @RequestParam(name = "status", required = false) Integer status,
                                    @RequestParam(name = "createTime", required = false) String createTime) {
        PagedVO<AdminUserVO> pagedVO = adminUserService.getUserList(pageNum, pageSize, keyword, status, createTime);
        return Result.success(Dict.create().set("list", pagedVO.getList()).set("total", pagedVO.getTotal()));
    }

    @Operation(summary = "用户详情")
    @GetMapping("system/user/{id}")
    public Result<AdminUserSimpleVO> getUser(@PathVariable("id") Integer id) {
        return Result.success(adminUserService.getUser(id));
    }

    @Operation(summary = "新增用户")
    @PostMapping("system/user")
    public Result<Integer> saveUser(@Valid @RequestBody UserSaveDTO dto) {
        return Result.success(adminUserService.saveUser(dto));
    }

    @Operation(summary = "编辑用户")
    @PutMapping("system/user/{id}")
    public Result<Boolean> editUser(@PathVariable("id") Integer id, @Valid @RequestBody UserSaveDTO dto) {
        return Result.success(adminUserService.editUser(id, dto));
    }

    @Operation(summary = "删除用户")
    @DeleteMapping("system/user")
    public Result<Boolean> deleteUser(@RequestBody Map<String, List<Integer>> request) {
        return Result.success(adminUserService.deleteUser(request.get("ids")));
    }

    @Operation(summary = "用户已分配角色")
    @GetMapping("system/user/{id}/role")
    public Result<List<Integer>> getUserRoles(@PathVariable("id") Integer id) {
        AdminUserSimpleVO user = adminUserService.getUser(id);
        return Result.success(user == null ? Collections.<Integer>emptyList() : user.getRoleIds());
    }

    @Operation(summary = "分配用户角色")
    @PutMapping("system/user/{id}/role")
    public Result<Boolean> saveUserRoles(@PathVariable("id") Integer id,
                                         @RequestBody Map<String, List<Integer>> request) {
        return Result.success(adminUserService.saveUserRoles(id, request.get("roleIds")));
    }

    //******************************************************* role *******************************************************//

    @Operation(summary = "角色下拉")
    @GetMapping("system/role/dict")
    public Result<List<Dict>> getRole() {
        List<Dict> dictList = new ArrayList<>();
        for (AdminRoleEntity entity : adminRoleService.getList()) {
            dictList.add(Dict.create().set("label", entity.getName()).set("value", entity.getId()));
        }
        return Result.success(dictList);
    }

    @Operation(summary = "角色列表")
    @GetMapping("system/role/list")
    public Result<List<AdminRoleVO>> getRoleList() {
        return Result.success(adminRoleService.getRoleList());
    }

    @Operation(summary = "菜单权限树")
    @GetMapping("system/role/permission/tree")
    public Result<List<RolePermissionVO>> getRoleTreeList() {
        return Result.success(adminRoleService.getRoleTreeList());
    }

    @Operation(summary = "角色详情")
    @GetMapping("system/role/{id}")
    public Result<AdminRoleVO> getRole(@PathVariable("id") Integer id) {
        return Result.success(adminRoleService.getRole(id));
    }

    @Operation(summary = "新增角色")
    @PostMapping("system/role")
    public Result<Integer> saveRole(@Valid @RequestBody RoleSaveDTO dto) {
        return Result.success(adminRoleService.saveRole(dto));
    }

    @Operation(summary = "编辑角色")
    @PutMapping("system/role/{id}")
    public Result<Boolean> editRole(@PathVariable("id") Integer id, @Valid @RequestBody RoleSaveDTO dto) {
        return Result.success(adminRoleService.editRole(id, dto));
    }

    @Operation(summary = "删除角色")
    @DeleteMapping("system/role")
    public Result<Boolean> deleteRole(@RequestBody Map<String, List<Integer>> request) {
        return Result.success(adminRoleService.deleteRole(request.get("ids")));
    }

    @Operation(summary = "分配角色菜单")
    @PutMapping("system/role/{id}/permission")
    public Result<Boolean> editRoleMenu(@PathVariable("id") Integer id,
                                        @RequestBody Map<String, List<Integer>> request) {
        return Result.success(adminRoleService.editRoleMenu(id, request.get("menuIds")));
    }
}
