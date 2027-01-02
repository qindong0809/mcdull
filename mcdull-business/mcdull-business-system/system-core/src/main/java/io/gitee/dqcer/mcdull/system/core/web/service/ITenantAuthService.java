package io.gitee.dqcer.mcdull.system.core.web.service;

import io.gitee.dqcer.mcdull.system.core.model.dto.TenantAdminAddDTO;
import io.gitee.dqcer.mcdull.system.core.model.vo.MenuTreeVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.TenantUserVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.TenantVO;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Set;

public interface ITenantAuthService {
    List<TenantUserVO> listUsers(Integer tenantId);

    /** 租户管理员列表：仅返回关联该租户且 administrator_flag=1 的用户 */
    List<TenantUserVO> listAdmins(Integer tenantId);

    void addUsers(Integer tenantId, List<Integer> userIds);

    void removeUsers(Integer tenantId, List<Integer> userIds);

    /** 平台侧在平台库 sys_user 新建管理员并关联 tenant_id（administrator_flag=1） */
    Integer createAdmin(TenantAdminAddDTO dto);

    List<MenuTreeVO> menuTree(Integer tenantId, String applicationCode);

    void saveMenus(Integer tenantId, List<Integer> menuIds);

    Set<Integer> authorizedTenantIds(Integer userId);

    List<TenantVO> tenantList(Set<Integer> tenantIds);

    List<String> applicationCodes(Integer tenantId);

    Set<Integer> menuIds(Integer tenantId);

    Integer currentTenantId(HttpServletRequest request);

    void validateCurrentTenant(Integer tenantId);
}
