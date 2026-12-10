package io.gitee.dqcer.mcdull.system.core.config.interceptor;

import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.StrUtil;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.framework.redis.cache.ICache;
import io.gitee.dqcer.mcdull.framework.security.AbstractUserDetailsService;
import io.gitee.dqcer.mcdull.framework.security.StpKit;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.AdminVO;
import io.gitee.dqcer.mcdull.system.core.web.service.ILoginService;
import io.gitee.dqcer.mcdull.system.core.web.service.IUserService;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminUserService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * @author dqcer
 */
@Component
public class StpInterfaceImpl extends AbstractUserDetailsService {

    @Resource
    private ILoginService loginService;
    @Resource
    private ICache redissonCache;
    @Resource
    private IUserService userService;
    @Resource
    private IAdminUserService adminUserService;

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        if (StpKit.ADMIN.getLoginType().equals(loginType)) {
            return getAdministratorPermissionList(loginId);
        }
        return super.getPermissionList(loginId, loginType);
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        if (StpKit.ADMIN.getLoginType().equals(loginType)) {
            return Collections.emptyList();
        }
        return super.getRoleList(loginId, loginType);
    }

    private List<String> getAdministratorPermissionList(Object loginId) {
        AdminVO admin = adminUserService.getAdminInfo(Convert.toInt(loginId));
        if (admin == null) {
            return Collections.emptyList();
        }
        if (Boolean.TRUE.equals(admin.getAdministratorFlag())) {
            return ListUtil.of(GlobalConstant.ALL_CODE);
        }
        return new ArrayList<>(admin.getPermissions() == null ? Collections.emptyList() : admin.getPermissions());
    }

    @Override
    protected List<String> permissionList(Object userId) {
        Integer id = Convert.toInt(userId);
        String cacheKeyFormat = CharSequenceUtil.format( "current:user:{}:permission:list", id);
        if (UserContextHolder.isAdmin()) {
            return ListUtil.of(GlobalConstant.ALL_CODE);
        }
        // 权限为空不缓存：避免刚授予权限后 30 秒内仍被判定无权限
        return redissonCache.getListOrSetPrefixed(cacheKeyFormat, String.class, () -> loginService.getPermissionList(id), 60, false);
    }

    @Override
    protected List<String> roleList(Object userId) {
        Integer id = Convert.toInt(userId);
        String cacheKeyFormat = CharSequenceUtil.format( "current:user:{}:role:list", id);
        // 角色为空不缓存：避免刚分配角色后 30 秒内仍被判定无角色
        return redissonCache.getListOrSetPrefixed(cacheKeyFormat, String.class, () -> loginService.getRoleList(id), 60, false);
    }

}
