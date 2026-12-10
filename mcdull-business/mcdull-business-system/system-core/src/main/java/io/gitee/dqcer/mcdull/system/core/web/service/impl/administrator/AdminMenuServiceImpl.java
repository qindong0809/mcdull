package io.gitee.dqcer.mcdull.system.core.web.service.impl.administrator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.gitee.dqcer.mcdull.system.core.model.bo.MenuInfoBO;
import io.gitee.dqcer.mcdull.system.core.model.bo.PermissionBO;
import io.gitee.dqcer.mcdull.system.core.model.entity.administrator.AdminMenuEntity;
import io.gitee.dqcer.mcdull.system.core.web.mapper.administrator.AdminMenuMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminMenuService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 后台管理菜单与权限。
 *
 * <p>数据来自独立的 administrator_menu 表，按 parent_id=0 找到后台根节点，返回其子节点作为顶层菜单。</p>
 */
@Service
public class AdminMenuServiceImpl implements IAdminMenuService {

    @Resource
    private AdminMenuMapper adminMenuMapper;

    @Override
    public List<MenuInfoBO> menuList() {
        List<AdminMenuEntity> all = loadAll();
        Integer rootId = all.stream()
                .filter(menu -> Objects.equals(menu.getParentId(), 0))
                .map(AdminMenuEntity::getId)
                .findFirst()
                .orElse(null);
        if (rootId == null) {
            return Collections.emptyList();
        }
        List<MenuInfoBO> menus = all.stream()
                .filter(menu -> menu.getMenuType() != null && menu.getMenuType() <= 2)
                .map(this::toMenuBO)
                .collect(Collectors.toList());
        return buildMenuTree(menus, rootId);
    }

    @Override
    public List<PermissionBO> permissionList() {
        return loadAll().stream()
                .filter(menu -> Objects.equals(menu.getMenuType(), 3))
                .map(this::toPermissionBO)
                .collect(Collectors.toList());
    }

    private List<AdminMenuEntity> loadAll() {
        return adminMenuMapper.selectList(new LambdaQueryWrapper<AdminMenuEntity>()
                .eq(AdminMenuEntity::getInactive, false)
                .eq(AdminMenuEntity::getDelFlag, false)
                .orderByAsc(AdminMenuEntity::getSort));
    }

    private List<MenuInfoBO> buildMenuTree(List<MenuInfoBO> all, Integer parentId) {
        return all.stream()
                .filter(menu -> Objects.equals(parentId, menu.getParentId()))
                .peek(menu -> menu.setChildren(buildMenuTree(all, menu.getId())))
                .collect(Collectors.toList());
    }

    private MenuInfoBO toMenuBO(AdminMenuEntity entity) {
        MenuInfoBO bo = new MenuInfoBO();
        bo.setId(entity.getId());
        bo.setParentId(entity.getParentId());
        bo.setTitle(entity.getMenuName());
        bo.setType(entity.getMenuType());
        bo.setName(null);
        bo.setIsExternal(entity.getFrameFlag());
        bo.setIsCache(entity.getCacheFlag());
        bo.setIsHidden(!Boolean.TRUE.equals(entity.getVisibleFlag()));
        bo.setSort(entity.getSort());
        bo.setPermission(entity.getCode());
        return bo;
    }

    private PermissionBO toPermissionBO(AdminMenuEntity entity) {
        PermissionBO bo = new PermissionBO();
        bo.setId(entity.getId());
        bo.setName(entity.getMenuName());
        bo.setCode(entity.getCode());
        bo.setParentId(entity.getContextMenuId() == null ? entity.getParentId() : entity.getContextMenuId());
        return bo;
    }
}
