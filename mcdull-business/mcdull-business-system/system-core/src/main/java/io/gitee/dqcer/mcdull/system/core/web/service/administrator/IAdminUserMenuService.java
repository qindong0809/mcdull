package io.gitee.dqcer.mcdull.system.core.web.service.administrator;

import com.baomidou.mybatisplus.extension.service.IService;
import io.gitee.dqcer.mcdull.system.core.model.entity.administrator.AdminUserMenuEntity;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface IAdminUserMenuService extends IService<AdminUserMenuEntity> {

    Map<Integer, List<Integer>> getUserMenu();

    List<Integer> getUserMenuIds(Integer userId);

    void saveUserMenu(Integer userId, List<Integer> menuIds);

    void deleteByUserIds(List<Integer> userIds);

    void replaceUsersMenu(Set<Integer> oldMenuIds, Collection<Integer> newMenuIds);
}
