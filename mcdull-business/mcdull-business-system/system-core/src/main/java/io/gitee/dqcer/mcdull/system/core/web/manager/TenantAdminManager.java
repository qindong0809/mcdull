package io.gitee.dqcer.mcdull.system.core.web.manager;

import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.system.core.model.dto.TenantAdminAddDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.TenantEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.TenantUserEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.UserEntity;
import io.gitee.dqcer.mcdull.system.core.model.enums.TenantInitStatusEnum;
import io.gitee.dqcer.mcdull.system.core.web.mapper.TenantMapper;
import io.gitee.dqcer.mcdull.system.core.web.mapper.TenantUserMapper;
import io.gitee.dqcer.mcdull.system.core.web.mapper.UserMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

/**
 * 平台侧为租户创建管理员账号。
 *
 * <p>所有非后台平台用户统一在平台库 sys_user 中管理，并通过 platform_tenant_user 关联 tenant_id；
 * 登录时由该关联解析用户可访问的租户。本管理器只在平台库写 sys_user 与租户-用户关系，
 * 不直连 tenant_{id} 库，也不参与租户库事务。</p>
 *
 * @author dqcer
 */
@Slf4j
@Component
public class TenantAdminManager {

    private static final int DEFAULT_DEPARTMENT_ID = 1;

    @Resource
    private TenantMapper tenantMapper;
    @Resource
    private TenantUserMapper tenantUserMapper;
    @Resource
    private UserMapper userMapper;
    @Resource
    private IPasswordManager passwordManager;

    @Transactional(rollbackFor = Exception.class)
    public Integer createAdmin(TenantAdminAddDTO dto) {
        TenantEntity tenant = tenantMapper.selectById(dto.getTenantId());
        if (tenant == null || Boolean.TRUE.equals(tenant.getDelFlag())) {
            throw new BusinessException("system.tenant.not.exist");
        }
        if (!TenantInitStatusEnum.SUCCESS.getCode().equals(tenant.getInitStatus())) {
            throw new BusinessException("system.tenant.init.force.invalid");
        }
        String loginName = dto.getLoginName().trim();
        if (userMapper.selectIdByLoginNameKey(loginName.toLowerCase()) != null) {
            throw new BusinessException("system.user.account.exists");
        }
        String encodedPwd = passwordManager.encodeFromWeb(dto.getPassword());
        Integer operatorId = UserContextHolder.userId();
        Date now = new Date();

        UserEntity user = new UserEntity();
        user.setLoginName(loginName);
        user.setLoginPwd(encodedPwd);
        user.setActualName(dto.getActualName().trim());
        user.setEmail(dto.getEmail() == null ? "" : dto.getEmail().trim());
        user.setGender(0);
        user.setPhone(dto.getPhone() == null ? "" : dto.getPhone().trim());
        user.setDepartmentId(DEFAULT_DEPARTMENT_ID);
        user.setAdministratorFlag(true);
        user.setCreatedBy(operatorId == null ? 0 : operatorId);
        user.setCreatedTime(now);
        user.setInactive(false);
        user.setDelFlag(false);
        userMapper.insert(user);
        Integer userId = user.getId();

        TenantUserEntity relation = new TenantUserEntity();
        relation.setTenantId(dto.getTenantId());
        relation.setUserId(userId);
        relation.setCreatedBy(operatorId == null ? 0 : operatorId);
        relation.setCreatedTime(now);
        relation.setInactive(false);
        relation.setDelFlag(false);
        tenantUserMapper.insert(relation);
        return userId;
    }
}
