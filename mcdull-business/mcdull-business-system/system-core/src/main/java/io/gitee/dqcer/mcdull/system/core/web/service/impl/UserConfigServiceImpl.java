package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.storage.CacheUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.IMutableUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.UnifySession;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.framework.mysql.basic.BasicCurdServiceImpl;
import io.gitee.dqcer.mcdull.system.core.model.dto.UserConfigDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.UserConfigEntity;
import io.gitee.dqcer.mcdull.system.core.web.mapper.UserConfigMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.IUserConfigService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Set;

@Service
public class UserConfigServiceImpl
    extends BasicCurdServiceImpl<UserConfigMapper, UserConfigEntity> implements IUserConfigService {

    private static final String DEFAULT_LANGUAGE = "zh_CN";
    private static final String DEFAULT_TIMEZONE = "Asia/Shanghai";
    private static final String DEFAULT_DATE_FORMAT = "yyyy-MM-dd HH:mm:ss";
    private static final Set<String> SUPPORTED_LANGUAGES = Set.of("zh_CN", "en_US");
    private static final Set<String> SUPPORTED_DATE_FORMATS = Set.of(
        "yyyy-MM-dd",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy/MM/dd HH:mm:ss",
        "dd/MM/yyyy HH:mm:ss",
        "MM/dd/yyyy HH:mm:ss"
    );

    @Override
    public UserConfigEntity get(Integer userId) {
        LambdaQueryWrapper<UserConfigEntity> query = Wrappers.lambdaQuery();
        query.eq(UserConfigEntity::getUserId, userId);
        query.orderByDesc(UserConfigEntity::getId);
        return baseMapper.selectList(query).stream().findFirst().orElse(null);
    }

    @Override
    public UserConfigEntity getWithDefault(Integer userId) {
        UserConfigEntity config = this.get(userId);
        if (config == null) {
            config = new UserConfigEntity();
            config.setUserId(userId);
        }
        if (StrUtil.isBlank(config.getLanguage()) || !SUPPORTED_LANGUAGES.contains(config.getLanguage())) {
            config.setLanguage(DEFAULT_LANGUAGE);
        }
        if (StrUtil.isBlank(config.getTimezone()) || !isValidTimezone(config.getTimezone())) {
            config.setTimezone(DEFAULT_TIMEZONE);
        }
        if (StrUtil.isBlank(config.getDateFormat()) || !SUPPORTED_DATE_FORMATS.contains(config.getDateFormat())) {
            config.setDateFormat(DEFAULT_DATE_FORMAT);
        }
        if (config.getAppendTimezoneStyle() == null) {
            config.setAppendTimezoneStyle(false);
        }
        return config;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserConfigEntity save(UserConfigDTO dto) {
        Integer userId = UserContextHolder.userId();
        if (userId == null || userId <= 0) {
            throw new BusinessException("system.user.config.not.login");
        }
        if (!SUPPORTED_LANGUAGES.contains(dto.getLanguage())) {
            throw new BusinessException("system.user.config.language.invalid");
        }
        if (!isValidTimezone(dto.getTimezone())) {
            throw new BusinessException("system.user.config.timezone.invalid");
        }
        if (!SUPPORTED_DATE_FORMATS.contains(dto.getDateFormat())) {
            throw new BusinessException("system.user.config.date.format.invalid");
        }

        UserConfigEntity config = this.get(userId);
        if (config == null) {
            config = new UserConfigEntity();
            config.setUserId(userId);
        }
        config.setLanguage(dto.getLanguage());
        config.setTimezone(dto.getTimezone());
        config.setDateFormat(dto.getDateFormat());
        config.setAppendTimezoneStyle(dto.getAppendTimezoneStyle());

        if (config.getId() == null) {
            this.save(config);
        } else {
            this.updateById(config);
        }
        this.refreshSession(config);
        return config;
    }

    private boolean isValidTimezone(String timezone) {
        try {
            ZoneId.of(timezone);
            return true;
        } catch (DateTimeException e) {
            return false;
        }
    }

    private void refreshSession(UserConfigEntity config) {
        CacheUserSession cache = StpUtil.getSession().get(GlobalConstant.CACHE_CURRENT_USER, new CacheUserSession());
        cache.setLanguage(config.getLanguage());
        cache.setZoneIdStr(config.getTimezone());
        cache.setDateFormat(config.getDateFormat());
        cache.setAppendTimezoneStyle(config.getAppendTimezoneStyle());
        StpUtil.getSession().set(GlobalConstant.CACHE_CURRENT_USER, cache);

        IMutableUserSession session = UserContextHolder.writable();
        if (session == null) {
            session = new UnifySession();
        }
        session.copyCommon(cache);
        UserContextHolder.setSession(session);
    }
}
