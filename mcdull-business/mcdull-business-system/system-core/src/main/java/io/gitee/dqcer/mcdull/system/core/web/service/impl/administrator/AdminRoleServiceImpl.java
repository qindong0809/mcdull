package io.gitee.dqcer.mcdull.system.core.web.service.impl.administrator;

import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSONArray;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.gitee.dqcer.mcdull.system.core.model.bo.MenuInfoBO;
import io.gitee.dqcer.mcdull.system.core.model.bo.PermissionBO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.RoleSaveDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.administrator.AdminRoleEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.AdminRoleVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.RolePermissionVO;
import io.gitee.dqcer.mcdull.system.core.web.mapper.administrator.AdminRoleMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminMenuService;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminRoleMenuService;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminRoleService;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminUserRoleService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class AdminRoleServiceImpl extends ServiceImpl<AdminRoleMapper, AdminRoleEntity> implements IAdminRoleService {

    @Resource
    private IAdminMenuService adminMenuService;
    @Resource
    private IAdminRoleMenuService adminRoleMenuService;
    @Resource
    private IAdminUserRoleService adminUserRoleService;

    @Override
    public List<AdminRoleEntity> getList() {
        return super.list();
    }

    @Override
    public List<AdminRoleVO> getRoleList() {
        Map<Integer, List<Integer>> roleMenuMap = adminRoleMenuService.getRoleMenu();
        return this.getList().stream().map(entity -> {
            AdminRoleVO vo = new AdminRoleVO();
            vo.setId(entity.getId());
            vo.setName(entity.getName());
            vo.setCode(entity.getCode());
            vo.setDescription(entity.getDescription());
            vo.setSort(entity.getSort());
            vo.setCreateTime(entity.getCreatedTime());
            vo.setUpdateTime(entity.getUpdatedTime());
            vo.setMenuIds(roleMenuMap.getOrDefault(entity.getId(), Collections.emptyList()));
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public List<RolePermissionVO> getRoleTreeList() {
        List<RolePermissionVO> list = JSONArray.from(adminMenuService.menuList()).toJavaList(RolePermissionVO.class);
        Map<Integer, List<PermissionBO>> permissionMap = adminMenuService.permissionList().stream()
                .collect(Collectors.groupingBy(PermissionBO::getParentId));
        this.buildTree(list, permissionMap);
        return list;
    }

    @Override
    public AdminRoleVO getRole(Integer id) {
        return this.getRoleList().stream()
                .filter(role -> role.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public Integer saveRole(RoleSaveDTO dto) {
        AdminRoleEntity entity = new AdminRoleEntity();
        entity.setName(dto.getName());
        entity.setCode(dto.getCode());
        entity.setDescription(dto.getDescription());
        entity.setSort(dto.getSort() == null ? 999 : dto.getSort());
        super.save(entity);
        return entity.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public Boolean editRole(Integer id, RoleSaveDTO dto) {
        AdminRoleEntity entity = super.getById(id);
        if (ObjectUtil.isNull(entity)) {
            return false;
        }
        entity.setName(dto.getName());
        entity.setCode(dto.getCode());
        entity.setDescription(dto.getDescription());
        entity.setSort(dto.getSort() == null ? 999 : dto.getSort());
        super.updateById(entity);
        return true;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public Boolean deleteRole(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return true;
        }
        adminRoleMenuService.deleteByRoleIds(ids);
        adminUserRoleService.deleteByRoleIds(ids);
        return super.removeByIds(ids);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public Boolean editRoleMenu(Integer id, List<Integer> menuIds) {
        if (super.getById(id) == null) {
            return false;
        }
        adminRoleMenuService.saveRoleMenu(id, menuIds);
        return true;
    }

    private void buildTree(List<RolePermissionVO> list, Map<Integer, List<PermissionBO>> permissionMap) {
        for (RolePermissionVO permissionVO : list) {
            Integer type = permissionVO.getType();
            if (ObjectUtil.equal(type, 2)) {
                Integer menuId = permissionVO.getId();
                List<PermissionBO> permissionBOS = permissionMap.get(menuId);
                if (permissionBOS != null && !permissionBOS.isEmpty()) {
                    List<RolePermissionVO> children = new ArrayList<>();
                    for (PermissionBO permissionBO : permissionBOS) {
                        RolePermissionVO child = new RolePermissionVO();
                        child.setId(permissionBO.getId());
                        child.setTitle(permissionBO.getName());
                        child.setType(3);
                        child.setPermission(permissionBO.getCode());
                        child.setParentId(permissionBO.getParentId());
                        children.add(child);
                    }
                    permissionVO.setChildren(children);
                }
            } else if (permissionVO.getChildren() != null) {
                buildTree(permissionVO.getChildren(), permissionMap);
            }
        }
    }
}
