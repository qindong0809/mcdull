package io.gitee.dqcer.mcdull.system.core.web.service.impl.administrator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.gitee.dqcer.mcdull.system.core.model.entity.administrator.AdminUserRoleEntity;
import io.gitee.dqcer.mcdull.system.core.web.mapper.administrator.AdminUserRoleMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminUserRoleService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class AdminUserRoleServiceImpl extends ServiceImpl<AdminUserRoleMapper, AdminUserRoleEntity>
        implements IAdminUserRoleService {

    @Override
    public Map<Integer, List<Integer>> getUserRole() {
        return baseMapper.selectList(new LambdaQueryWrapper<>()).stream().collect(
                Collectors.groupingBy(AdminUserRoleEntity::getUserId,
                        Collectors.mapping(AdminUserRoleEntity::getRoleId, Collectors.toList())));
    }

    @Override
    public List<Integer> getRoleIdsByUserId(Integer userId) {
        if (userId == null) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<AdminUserRoleEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AdminUserRoleEntity::getUserId, userId);
        return baseMapper.selectList(wrapper).stream()
                .map(AdminUserRoleEntity::getRoleId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void saveUserRoles(Integer userId, List<Integer> roleIds) {
        LambdaQueryWrapper<AdminUserRoleEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AdminUserRoleEntity::getUserId, userId);
        baseMapper.delete(wrapper);
        List<Integer> distinct = Optional.ofNullable(roleIds).orElseGet(Collections::emptyList).stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (distinct.isEmpty()) {
            return;
        }
        List<AdminUserRoleEntity> entities = distinct.stream().map(roleId -> {
            AdminUserRoleEntity entity = new AdminUserRoleEntity();
            entity.setUserId(userId);
            entity.setRoleId(roleId);
            entity.setCreatedTime(new Date());
            return entity;
        }).collect(Collectors.toList());
        this.saveBatch(entities);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void deleteByUserIds(List<Integer> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        LambdaQueryWrapper<AdminUserRoleEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(AdminUserRoleEntity::getUserId, userIds);
        baseMapper.delete(wrapper);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void deleteByRoleIds(List<Integer> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        LambdaQueryWrapper<AdminUserRoleEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(AdminUserRoleEntity::getRoleId, roleIds);
        baseMapper.delete(wrapper);
    }
}
