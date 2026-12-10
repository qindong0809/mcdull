package io.gitee.dqcer.mcdull.system.core.web.service.impl.administrator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.gitee.dqcer.mcdull.system.core.model.entity.administrator.AdminRoleMenuEntity;
import io.gitee.dqcer.mcdull.system.core.web.mapper.administrator.AdminRoleMenuMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminRoleMenuService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class AdminRoleMenuServiceImpl extends ServiceImpl<AdminRoleMenuMapper, AdminRoleMenuEntity>
        implements IAdminRoleMenuService {

    @Override
    public Map<Integer, List<Integer>> getRoleMenu() {
        return baseMapper.selectList(new LambdaQueryWrapper<>()).stream().collect(
                Collectors.groupingBy(AdminRoleMenuEntity::getRoleId,
                        Collectors.mapping(AdminRoleMenuEntity::getMenuId, Collectors.toList())));
    }

    @Override
    public List<Integer> getMenuIdsByRoleIds(Collection<Integer> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<AdminRoleMenuEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(AdminRoleMenuEntity::getRoleId, roleIds);
        return baseMapper.selectList(wrapper).stream()
                .map(AdminRoleMenuEntity::getMenuId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void saveRoleMenu(Integer roleId, List<Integer> menuIds) {
        deleteByRoleIds(Collections.singletonList(roleId));
        List<Integer> distinct = Optional.ofNullable(menuIds).orElseGet(Collections::emptyList).stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (distinct.isEmpty()) {
            return;
        }
        List<AdminRoleMenuEntity> entities = distinct.stream().map(menuId -> {
            AdminRoleMenuEntity entity = new AdminRoleMenuEntity();
            entity.setRoleId(roleId);
            entity.setMenuId(menuId);
            entity.setCreatedTime(new Date());
            return entity;
        }).collect(Collectors.toList());
        this.saveBatch(entities);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void deleteByRoleIds(List<Integer> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        LambdaQueryWrapper<AdminRoleMenuEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(AdminRoleMenuEntity::getRoleId, roleIds);
        baseMapper.delete(wrapper);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void deleteByMenuIds(List<Integer> menuIds) {
        if (menuIds == null || menuIds.isEmpty()) {
            return;
        }
        LambdaQueryWrapper<AdminRoleMenuEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(AdminRoleMenuEntity::getMenuId, menuIds);
        baseMapper.delete(wrapper);
    }
}
