package io.gitee.dqcer.mcdull.system.core.web.service.administrator;

import com.baomidou.mybatisplus.extension.service.IService;
import io.gitee.dqcer.mcdull.system.core.model.entity.administrator.AdminRoleMenuEntity;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface IAdminRoleMenuService extends IService<AdminRoleMenuEntity> {

    Map<Integer, List<Integer>> getRoleMenu();

    List<Integer> getMenuIdsByRoleIds(Collection<Integer> roleIds);

    void saveRoleMenu(Integer roleId, List<Integer> menuIds);

    void deleteByRoleIds(List<Integer> roleIds);

    void deleteByMenuIds(List<Integer> menuIds);
}
