package io.gitee.dqcer.mcdull.system.core.web.service.impl.administrator;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.gitee.dqcer.mcdull.system.core.model.bo.MenuInfoBO;
import io.gitee.dqcer.mcdull.system.core.model.bo.PermissionBO;
import io.gitee.dqcer.mcdull.system.core.model.entity.MenuEntity;
import io.gitee.dqcer.mcdull.system.core.web.mapper.MenuMapper;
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
 * <p>数据来自 sys_menu 中 application_code='administrator' 的记录，
 * 按 parent_id=0 找到后台根节点，返回其子节点作为顶层菜单。
 * 不再依赖 application-menu.yml，也不依赖固定菜单 id。</p>
 */
@Service
public class AdminMenuServiceImpl implements IAdminMenuService {

    private static final String ADMIN_APPLICATION_CODE = "administrator";

    @Resource
    private MenuMapper menuMapper;

    @Override
    public List<MenuInfoBO> menuList() {
        List<MenuEntity> all = loadAll();
        Integer rootId = all.stream()
                .filter(menu -> Objects.equals(menu.getParentId(), 0))
                .map(MenuEntity::getId)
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

    private List<MenuEntity> loadAll() {
        return menuMapper.selectList(new LambdaQueryWrapper<MenuEntity>()
                .eq(MenuEntity::getApplicationCode, ADMIN_APPLICATION_CODE)
                .eq(MenuEntity::getInactive, false)
                .orderByAsc(MenuEntity::getSort));
    }

    private List<MenuInfoBO> buildMenuTree(List<MenuInfoBO> all, Integer parentId) {
        return all.stream()
                .filter(menu -> Objects.equals(parentId, menu.getParentId()))
                .peek(menu -> menu.setChildren(buildMenuTree(all, menu.getId())))
                .collect(Collectors.toList());
    }

    private MenuInfoBO toMenuBO(MenuEntity entity) {
        MenuInfoBO bo = new MenuInfoBO();
        bo.setId(entity.getId());
        bo.setParentId(entity.getParentId());
        bo.setTitle(entity.getMenuName());
        bo.setType(entity.getMenuType());
        bo.setPath(entity.getPath());
        bo.setName(null);
        bo.setComponent(entity.getComponent());
        bo.setIcon(entity.getIcon());
        bo.setIsExternal(entity.getFrameFlag());
        bo.setIsCache(entity.getCacheFlag());
        bo.setIsHidden(!Boolean.TRUE.equals(entity.getVisibleFlag()));
        bo.setSort(entity.getSort());
        bo.setPermission(entity.getWebPerms());
        return bo;
    }

    private PermissionBO toPermissionBO(MenuEntity entity) {
        PermissionBO bo = new PermissionBO();
        bo.setId(entity.getId());
        bo.setName(entity.getMenuName());
        bo.setCode(StrUtil.isNotBlank(entity.getWebPerms()) ? entity.getWebPerms() : entity.getApiPerms());
        bo.setParentId(entity.getContextMenuId() == null ? entity.getParentId() : entity.getContextMenuId());
        return bo;
    }
}
