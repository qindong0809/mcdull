package io.gitee.dqcer.mcdull.system.core.web.service.administrator;

import io.gitee.dqcer.mcdull.system.core.model.bo.PermissionBO;
import io.gitee.dqcer.mcdull.system.core.model.bo.MenuInfoBO;

import java.util.List;

public interface IAdminMenuService {

    List<MenuInfoBO> menuList();

   List<PermissionBO> permissionList();
}
