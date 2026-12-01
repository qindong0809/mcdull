package io.gitee.dqcer.mcdull.system.core.web.service.impl.administrator;

import io.gitee.dqcer.mcdull.system.core.model.bo.PermissionBO;
import io.gitee.dqcer.mcdull.system.core.model.bo.MenuInfoBO;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminMenuService;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "administration.account")
public class AdminMenuServiceImpl implements IAdminMenuService {

    private List<MenuInfoBO> menu;

    private List<PermissionBO> permission;


    @Override
    public List<MenuInfoBO> menuList() {
        return menu;
    }

    @Override
    public List<PermissionBO> permissionList() {
        return permission;
    }
}
