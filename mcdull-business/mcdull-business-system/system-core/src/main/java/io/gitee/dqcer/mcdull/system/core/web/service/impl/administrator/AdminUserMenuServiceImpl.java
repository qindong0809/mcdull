package io.gitee.dqcer.mcdull.system.core.web.service.impl.administrator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.gitee.dqcer.mcdull.system.core.model.entity.administrator.AdminUserMenuEntity;
import io.gitee.dqcer.mcdull.system.core.web.mapper.administrator.AdminUserMenuMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminUserMenuService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class AdminUserMenuServiceImpl extends ServiceImpl<AdminUserMenuMapper, AdminUserMenuEntity> implements IAdminUserMenuService {

    @Override
    public Map<Integer, List<Integer>> getUserMenu() {
        List<AdminUserMenuEntity> list = baseMapper.selectList(new LambdaQueryWrapper<>());
        return list.stream().collect(
                Collectors.groupingBy(AdminUserMenuEntity::getUserId,
                        Collectors.mapping(AdminUserMenuEntity::getMenuId, Collectors.toList()))
        );
    }

    @Override
    public List<Integer> getUserMenuIds(Integer userId) {
        if (userId == null) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<AdminUserMenuEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AdminUserMenuEntity::getUserId, userId);
        return baseMapper.selectList(queryWrapper).stream()
                .map(AdminUserMenuEntity::getMenuId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void saveUserMenu(Integer userId, List<Integer> menuIds) {
        LambdaQueryWrapper<AdminUserMenuEntity> deleteWrapper = new LambdaQueryWrapper<>();
        deleteWrapper.eq(AdminUserMenuEntity::getUserId, userId);
        baseMapper.delete(deleteWrapper);
        List<Integer> distinct = Optional.ofNullable(menuIds).orElseGet(Collections::emptyList).stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (distinct.isEmpty()) {
            return;
        }
        List<AdminUserMenuEntity> entities = distinct.stream().map(menuId -> {
            AdminUserMenuEntity entity = new AdminUserMenuEntity();
            entity.setUserId(userId);
            entity.setMenuId(menuId);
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
        LambdaQueryWrapper<AdminUserMenuEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(AdminUserMenuEntity::getUserId, userIds);
        baseMapper.delete(wrapper);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void replaceUsersMenu(Set<Integer> oldMenuIds, Collection<Integer> newMenuIds) {
        if (oldMenuIds == null || oldMenuIds.isEmpty()) {
            return;
        }
        Set<Integer> newSet = Optional.ofNullable(newMenuIds).orElseGet(Collections::emptySet).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Integer, List<Integer>> userMenu = this.getUserMenu();
        for (Map.Entry<Integer, List<Integer>> entry : userMenu.entrySet()) {
            if (oldMenuIds.equals(new HashSet<>(entry.getValue()))) {
                this.saveUserMenu(entry.getKey(), new ArrayList<>(newSet));
            }
        }
    }
}
