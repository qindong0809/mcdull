package io.gitee.dqcer.mcdull.system.core.flow.login;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.lang.Dict;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.ObjectUtil;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.storage.CacheUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.IMutableUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.framework.flow.node.ProcessHandler;
import io.gitee.dqcer.mcdull.framework.flow.node.TreeNode;
import io.gitee.dqcer.mcdull.framework.web.enums.IEnum;
import io.gitee.dqcer.mcdull.system.core.model.dto.LoginDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.UserConfigEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.UserEntity;
import io.gitee.dqcer.mcdull.system.core.model.enums.LoginDeviceEnum;
import io.gitee.dqcer.mcdull.system.core.model.enums.LoginLogResultTypeEnum;
import io.gitee.dqcer.mcdull.system.core.web.service.ILoginService;
import io.gitee.dqcer.mcdull.system.core.web.service.ITenantAuthService;
import io.gitee.dqcer.mcdull.system.core.web.service.IUserConfigService;
import io.gitee.dqcer.mcdull.system.core.web.service.IUserRoleService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component(value = "Authority")
@TreeNode(code = "Authority")
public class Authority implements ProcessHandler<LoginContext> {

    @Resource
    private ILoginService loginService;
    @Resource
    private IUserConfigService userConfigService;
    @Resource
    private ITenantAuthService tenantAuthService;
    @Resource
    private IUserRoleService userRoleService;

    @Override
    public void execute(LoginContext context) {
        LoginDTO dto = context.getLoginDTO();
        Dict dict = context.getDict();
        UserEntity userEntity = dict.get("user", new UserEntity());
        LoginDeviceEnum  deviceEnum = IEnum.getByCode(LoginDeviceEnum.class, dto.getLoginDevice());
        String device = LoginDeviceEnum.PC.getText();
        if (ObjectUtil.isNotNull(deviceEnum)) {
            device = deviceEnum.getText();
        }
        StpUtil.login(userEntity.getId(), device);
        CacheUserSession cache = this.buildCacheUser(userEntity);
        updateUserSession(cache);
        StpUtil.getSessionByLoginId(userEntity.getId(), true).set(GlobalConstant.CACHE_CURRENT_USER, cache);
        loginService.clearUserMenuCache(userEntity.getId());
        context.setVo(loginService.buildLogonVo(userEntity, cache.getRoleId()));
        dict.put("typeEnum", LoginLogResultTypeEnum.LOGIN_SUCCESS);
        context.setDict(dict);
    }

    private static void updateUserSession(CacheUserSession cacheUser) {
        IMutableUserSession session = UserContextHolder.writable();
        session.copyCommon(cacheUser);
        UserContextHolder.setSession(session);
    }

    private CacheUserSession buildCacheUser(UserEntity entity) {
        CacheUserSession cache = new CacheUserSession();
        cache.setUserId(String.valueOf(entity.getId()));
        cache.setTenantId(entity.getDepartmentId());
        cache.setTenantIds(BooleanUtil.isTrue(entity.getAdministratorFlag())
                ? tenantAuthService.allActiveTenantIds()
                : tenantAuthService.authorizedTenantIds(entity.getId()));
        cache.setAdministratorFlag(entity.getAdministratorFlag());
        cache.setLoginName(entity.getLoginName());
        // 多角色时按 roleId 升序取最小值，保证缓存 key 稳定不漂移
        Map<Integer, List<Integer>> roleMap = userRoleService.getRoleIdListMap(Collections.singletonList(entity.getId()));
        List<Integer> userRoleIds = roleMap.get(entity.getId());
        if (userRoleIds != null && !userRoleIds.isEmpty()) {
            cache.setRoleId(Collections.min(userRoleIds));
        }
        UserConfigEntity userConfig = userConfigService.getWithDefault(entity.getId());
        cache.setLanguage(userConfig.getLanguage());
        cache.setDateFormat(userConfig.getDateFormat());
        cache.setZoneIdStr(userConfig.getTimezone());
        cache.setAppendTimezoneStyle(userConfig.getAppendTimezoneStyle());
        return cache;
    }

    @Override
    public boolean extendParentNodeTryAttr() {
        return true;
    }

    @Override
    public boolean endNode() {
        return true;
    }
}
