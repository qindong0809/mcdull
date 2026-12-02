package io.gitee.dqcer.mcdull.system.core.flow.login;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.lang.Dict;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.ObjectUtil;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.storage.CacheUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.UnifySession;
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
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component(value = "Authority")
@TreeNode(code = "Authority")
public class Authority implements ProcessHandler<LoginContext> {

    @Resource
    private ILoginService loginService;
    @Resource
    private IUserConfigService userConfigService;
    @Resource
    private ITenantAuthService tenantAuthService;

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
        context.setVo(loginService.buildLogonVo(userEntity));
        dict.put("typeEnum", LoginLogResultTypeEnum.LOGIN_SUCCESS);
        context.setDict(dict);
    }

    private static void updateUserSession(CacheUserSession cacheUser) {
        UnifySession session = UserContextHolder.getSession();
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
        cache.setLanguage(Locale.SIMPLIFIED_CHINESE.getLanguage());
        cache.setLoginName(entity.getLoginName());
        UserConfigEntity userConfig = userConfigService.get(entity.getId());
        if (ObjUtil.isNotNull(userConfig)) {
            cache.setDateFormat(userConfig.getDateFormat());
            cache.setZoneIdStr(userConfig.getTimezone());
            cache.setAppendTimezoneStyle(userConfig.getAppendTimezoneStyle());
        } else {
            cache.setDateFormat(DatePattern.NORM_DATETIME_PATTERN);
            cache.setZoneIdStr("Asia/Shanghai");
            cache.setAppendTimezoneStyle(false);
        }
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
