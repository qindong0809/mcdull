package io.gitee.dqcer.mcdull.system.core.web.service.administrator;

import com.baomidou.mybatisplus.extension.service.IService;
import io.gitee.dqcer.mcdull.system.core.model.entity.administrator.AdminUserRoleEntity;

import java.util.List;
import java.util.Map;

public interface IAdminUserRoleService extends IService<AdminUserRoleEntity> {

    Map<Integer, List<Integer>> getUserRole();

    List<Integer> getRoleIdsByUserId(Integer userId);

    void saveUserRoles(Integer userId, List<Integer> roleIds);

    void deleteByUserIds(List<Integer> userIds);

    void deleteByRoleIds(List<Integer> roleIds);
}
