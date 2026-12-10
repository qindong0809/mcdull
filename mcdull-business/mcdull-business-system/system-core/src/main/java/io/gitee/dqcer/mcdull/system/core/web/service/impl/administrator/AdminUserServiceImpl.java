package io.gitee.dqcer.mcdull.system.core.web.service.impl.administrator;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.storage.CacheUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.IMutableUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.framework.base.util.PageUtil;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.framework.security.StpKit;
import io.gitee.dqcer.mcdull.system.core.model.bo.MenuInfoBO;
import io.gitee.dqcer.mcdull.system.core.model.bo.PermissionBO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.LogonDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.UserSaveDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.administrator.AdminUserEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.AdminMenuVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.AdminUserSimpleVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.AdminUserVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.AdminVO;
import io.gitee.dqcer.mcdull.system.core.web.mapper.administrator.AdminUserMapper;
import io.gitee.dqcer.mcdull.system.core.web.manager.IAdministratorPasswordManager;
import io.gitee.dqcer.mcdull.system.core.web.service.ICaptchaService;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminMenuService;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminRoleMenuService;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminUserRoleService;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminUserService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class AdminUserServiceImpl extends ServiceImpl<AdminUserMapper, AdminUserEntity> implements IAdminUserService {

    @Resource
    private ICaptchaService captchaService;
    @Resource
    private IAdminMenuService adminMenuService;
    @Resource
    private IAdminUserRoleService adminUserRoleService;
    @Resource
    private IAdminRoleMenuService adminRoleMenuService;
    @Resource
    private IAdministratorPasswordManager administratorPasswordManager;

    @Transactional(rollbackFor = Exception.class)
    @Override
    public String auth(LogonDTO dto) {
        this.validateCaptcha(dto.getCaptcha(), dto.getUuid());
        AdminUserEntity adminUser = this.getUserByLoginName(dto.getUsername());
        if (ObjectUtil.isNull(adminUser)) {
            throw new BusinessException("用户名或密码错误");
        }
        this.validatePassword(adminUser, dto.getPassword());
        this.validateAccountStatus(adminUser);
        StpKit.ADMIN.login(adminUser.getId());

        CacheUserSession cache = this.getCacheUserSession(adminUser);
        IMutableUserSession session = UserContextHolder.writable();
        session.copyCommon(cache);
        UserContextHolder.setSession(session);
        StpKit.ADMIN.getSessionByLoginId(adminUser.getId(), true)
                .set(GlobalConstant.CACHE_CURRENT_ADMINISTRATOR_USER, cache);
        this.initPwdResetTimeIfFirstLogin(adminUser);
        this.updateLastLoginTime(adminUser.getId());
        return StpKit.ADMIN.getTokenValue();
    }

    @Override
    public AdminVO getAdminInfo(Integer userId) {
        AdminUserEntity entity = super.getById(userId);
        if (ObjectUtil.isNull(entity)) {
            return null;
        }
        AdminVO vo = new AdminVO();
        vo.setId(entity.getId());
        vo.setUsername(entity.getLoginName());
        vo.setNickname(entity.getActualName());
        vo.setEmail(entity.getEmail());
        vo.setDescription(entity.getDescription());
        vo.setAdministratorFlag(entity.getAdministratorFlag());
        vo.setPwdResetTime(entity.getPwdResetTime());
        vo.setCreateTime(entity.getCreatedTime());
        vo.setRegistrationDate(entity.getCreatedTime());
        vo.setPwdExpired(false);
        vo.setPermissions(this.getPermissionList(entity));
        return vo;
    }

    @Override
    public List<AdminMenuVO> getUserRoute(Integer userId) {
        List<MenuInfoBO> allMenuList = adminMenuService.menuList();
        AdminUserEntity user = super.getById(userId);
        if (user == null || BooleanUtil.isFalse(user.getAdministratorFlag())) {
            List<Integer> menuIds = this.getMenuIdsByUser(userId);
            if (CollUtil.isEmpty(menuIds)) {
                return Collections.emptyList();
            }
            allMenuList = allMenuList.stream()
                    .filter(menu -> menuIds.contains(menu.getId()))
                    .collect(Collectors.toList());
        }
        List<AdminMenuVO> voList = new ArrayList<>();
        for (MenuInfoBO menuBO : allMenuList) {
            voList.add(BeanUtil.copyProperties(menuBO, AdminMenuVO.class));
        }
        return voList;
    }

    @Override
    public Map<Integer, String> getUserNameMap() {
        List<AdminUserEntity> list = super.list();
        return list.stream().collect(Collectors.toMap(AdminUserEntity::getId, AdminUserEntity::getActualName, (a, b) -> a));
    }

    @Override
    public PagedVO<AdminUserVO> getUserList(Integer pageNum, Integer pageSize, String keyword, Integer status, String createTime) {
        LambdaQueryWrapper<AdminUserEntity> wrapper = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(keyword)) {
            wrapper.and(w -> w.like(AdminUserEntity::getLoginName, keyword)
                    .or().like(AdminUserEntity::getActualName, keyword));
        }
        if (status != null) {
            wrapper.eq(AdminUserEntity::getInactive, ObjectUtil.equal(status, 2));
        }
        if (StrUtil.isNotBlank(createTime)) {
            wrapper.ge(AdminUserEntity::getCreatedTime, createTime);
        }
        wrapper.orderByDesc(AdminUserEntity::getId);
        List<AdminUserEntity> list = baseMapper.selectList(wrapper);
        Map<Integer, String> userNameMap = this.getUserNameMap();
        Map<Integer, List<Integer>> userRoleMap = adminUserRoleService.getUserRole();
        List<AdminUserVO> voList = new ArrayList<>();
        for (AdminUserEntity entity : list) {
            AdminUserVO vo = new AdminUserVO();
            vo.setId(entity.getId());
            vo.setUsername(entity.getLoginName());
            vo.setNickname(entity.getActualName());
            vo.setEmail(entity.getEmail());
            vo.setDescription(entity.getDescription());
            vo.setStatus(BooleanUtil.isTrue(entity.getInactive()) ? 2 : 1);
            vo.setAdministratorFlag(entity.getAdministratorFlag());
            vo.setCreateTime(entity.getCreatedTime());
            vo.setUpdateTime(entity.getUpdatedTime());
            vo.setCreateUserString(userNameMap.get(entity.getCreatedBy()));
            vo.setUpdateUserString(userNameMap.get(entity.getUpdatedBy()));
            vo.setRoleIds(userRoleMap.getOrDefault(entity.getId(), Collections.emptyList()));
            voList.add(vo);
        }
        return PageUtil.of(voList, pageSize, pageNum);
    }

    @Override
    public AdminUserSimpleVO getUser(Integer id) {
        AdminUserEntity entity = super.getById(id);
        if (ObjectUtil.isNull(entity)) {
            return null;
        }
        AdminUserSimpleVO vo = new AdminUserSimpleVO();
        vo.setId(entity.getId());
        vo.setUsername(entity.getLoginName());
        vo.setNickname(entity.getActualName());
        vo.setEmail(entity.getEmail());
        vo.setDescription(entity.getDescription());
        vo.setStatus(BooleanUtil.isTrue(entity.getInactive()) ? 2 : 1);
        vo.setAdministratorFlag(entity.getAdministratorFlag());
        vo.setCreateTime(entity.getCreatedTime());
        vo.setUpdateTime(entity.getUpdatedTime());
        Map<Integer, String> userNameMap = this.getUserNameMap();
        vo.setCreateUserString(userNameMap.get(entity.getCreatedBy()));
        vo.setUpdateUserString(userNameMap.get(entity.getUpdatedBy()));
        vo.setRoleIds(adminUserRoleService.getRoleIdsByUserId(id));
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public Integer saveUser(UserSaveDTO dto) {
        if (ObjectUtil.isNotNull(this.getUserByLoginName(dto.getUsername()))) {
            throw new BusinessException("登录账号已存在");
        }
        if (StrUtil.isBlank(dto.getPassword())) {
            throw new BusinessException("密码不能为空");
        }
        AdminUserEntity entity = new AdminUserEntity();
        entity.setLoginName(dto.getUsername());
        entity.setActualName(dto.getNickname());
        entity.setLoginPwd(administratorPasswordManager.encodeFromWeb(dto.getPassword()));
        entity.setEmail(dto.getEmail());
        entity.setDescription(dto.getDescription());
        entity.setInactive(ObjectUtil.equal(dto.getStatus(), 2));
        entity.setAdministratorFlag(false);
        super.save(entity);
        adminUserRoleService.saveUserRoles(entity.getId(), dto.getRoleIds());
        return entity.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public Boolean editUser(Integer id, UserSaveDTO dto) {
        AdminUserEntity entity = super.getById(id);
        if (ObjectUtil.isNull(entity)) {
            return false;
        }
        AdminUserEntity exists = this.getUserByLoginName(dto.getUsername());
        if (ObjectUtil.isNotNull(exists) && !exists.getId().equals(id)) {
            throw new BusinessException("登录账号已存在");
        }
        entity.setLoginName(dto.getUsername());
        entity.setActualName(dto.getNickname());
        if (StrUtil.isNotBlank(dto.getPassword())) {
            entity.setLoginPwd(administratorPasswordManager.encodeFromWeb(dto.getPassword()));
        }
        entity.setEmail(dto.getEmail());
        entity.setDescription(dto.getDescription());
        entity.setInactive(ObjectUtil.equal(dto.getStatus(), 2));
        super.updateById(entity);
        adminUserRoleService.saveUserRoles(id, dto.getRoleIds());
        return true;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public Boolean deleteUser(List<Integer> ids) {
        if (CollUtil.isEmpty(ids)) {
            return true;
        }
        CacheUserSession adminSession = StpKit.ADMIN.getSession()
                .get(GlobalConstant.CACHE_CURRENT_ADMINISTRATOR_USER, new CacheUserSession());
        Integer currentAdminId = Convert.toInt(adminSession.getUserId());
        if (currentAdminId != null && ids.contains(currentAdminId)) {
            throw new BusinessException("不能删除当前登录账号");
        }
        super.removeByIds(ids);
        adminUserRoleService.deleteByUserIds(ids);
        return true;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public Boolean saveUserRoles(Integer userId, List<Integer> roleIds) {
        adminUserRoleService.saveUserRoles(userId, roleIds);
        return true;
    }

    private Set<String> getPermissionList(AdminUserEntity entity) {
        if (BooleanUtil.isTrue(entity.getAdministratorFlag())) {
            return Collections.singleton(GlobalConstant.ALL_CODE);
        }
        List<Integer> menuIds = this.getMenuIdsByUser(entity.getId());
        Set<String> permissionList = new HashSet<>();
        if (CollUtil.isEmpty(menuIds)) {
            return permissionList;
        }
        for (PermissionBO permission : adminMenuService.permissionList()) {
            if (permission.getParentId() != null && menuIds.contains(permission.getParentId())) {
                permissionList.add(permission.getCode());
            }
        }
        return permissionList;
    }

    private List<Integer> getMenuIdsByUser(Integer userId) {
        List<Integer> roleIds = adminUserRoleService.getRoleIdsByUserId(userId);
        return adminRoleMenuService.getMenuIdsByRoleIds(roleIds);
    }

    private void initPwdResetTimeIfFirstLogin(AdminUserEntity adminUser) {
        if (ObjectUtil.isNull(adminUser.getPwdResetTime())) {
            adminUser.setPwdResetTime(new Date());
            this.updateById(adminUser);
        }
    }

    private CacheUserSession getCacheUserSession(AdminUserEntity adminUser) {
        CacheUserSession cache = new CacheUserSession();
        cache.setUserId(adminUser.getId().toString());
        cache.setTenantId(GlobalConstant.Number.NUMBER_0);
        cache.setAdministratorFlag(adminUser.getAdministratorFlag());
        cache.setLanguage(Locale.SIMPLIFIED_CHINESE.getLanguage());
        cache.setLoginName(adminUser.getLoginName());
        cache.setDateFormat(DatePattern.NORM_DATETIME_PATTERN);
        cache.setZoneIdStr("Asia/Shanghai");
        cache.setAppendTimezoneStyle(false);
        return cache;
    }

    private void validateCaptcha(String captcha, String uuid) {
        if (StrUtil.isBlank(captcha) || StrUtil.isBlank(uuid)) {
            throw new BusinessException("验证码不能为空");
        }
        captchaService.checkCaptcha(captcha, uuid);
    }

    private void validatePassword(AdminUserEntity adminUser, String inputPassword) {
        if (!administratorPasswordManager.matches(inputPassword, adminUser.getLoginPwd())) {
            throw new BusinessException("用户名或密码错误");
        }
    }

    private void validateAccountStatus(AdminUserEntity adminUser) {
        if (BooleanUtil.isTrue(adminUser.getInactive())) {
            throw new BusinessException("账号已被禁用");
        }
    }

    private void updateLastLoginTime(Integer userId) {
        AdminUserEntity updateEntity = new AdminUserEntity();
        updateEntity.setId(userId);
        updateEntity.setLastLoginTime(new Date());
        this.updateById(updateEntity);
    }

    private AdminUserEntity getUserByLoginName(String loginName) {
        LambdaQueryWrapper<AdminUserEntity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AdminUserEntity::getLoginName, loginName);
        return this.getOne(queryWrapper);
    }
}
