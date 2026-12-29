package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.system.core.model.entity.MenuEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.TenantEntity;
import io.gitee.dqcer.mcdull.system.core.model.enums.ApplicationEnum;
import io.gitee.dqcer.mcdull.system.core.model.vo.PortalAppVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.PortalOverviewVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.TenantVO;
import io.gitee.dqcer.mcdull.system.core.web.mapper.MenuMapper;
import io.gitee.dqcer.mcdull.system.core.web.mapper.TenantMapper;
import io.gitee.dqcer.mcdull.system.core.web.mapper.TenantMenuMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.IPortalService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class PortalServiceImpl implements IPortalService {

    @Resource
    private TenantMapper tenantMapper;
    @Resource
    private TenantMenuMapper tenantMenuMapper;
    @Resource
    private MenuMapper menuMapper;

    @Override
    public PortalOverviewVO overview(Integer tenantId) {
        PortalOverviewVO vo = new PortalOverviewVO();
        TenantEntity entity = tenantId == null ? null : tenantMapper.selectById(tenantId);
        if (entity != null) {
            TenantVO tenant = new TenantVO();
            tenant.setId(entity.getId());
            tenant.setTenantName(entity.getTenantName());
            tenant.setApplicationCode(entity.getApplicationCode() == null ? Collections.emptyList()
                    : JSON.parseArray(entity.getApplicationCode(), String.class));
            vo.setTenant(tenant);
        }
        Set<String> applicationCodes = entity == null || entity.getApplicationCode() == null
                ? Collections.emptySet()
                : new HashSet<>(JSON.parseArray(entity.getApplicationCode(), String.class));
        List<String> queriedPermissions = StpUtil.getPermissionList();
        List<String> permissionList = CollUtil.isEmpty(queriedPermissions)
                ? Collections.emptyList() : queriedPermissions;
        boolean administrator = UserContextHolder.isAdmin()
                || CollUtil.contains(permissionList, GlobalConstant.ALL_CODE);
        // 与 LoginServiceImpl.filterMenuByTenant 保持一致：
        // 租户管理员按「菜单白名单」推导可见应用，普通用户按「开通应用 ∩ 菜单白名单」推导
        Set<String> apps = tenantEnabledApps(tenantId, entity, administrator, applicationCodes);
        vo.setApps(Arrays.stream(ApplicationEnum.values())
                // 后台管理走独立 administrator_user 体系，不再作为业务门户应用暴露
                .filter(application -> application != ApplicationEnum.ADMINISTRATOR)
                .filter(application -> application.visibleTo(administrator, permissionList))
                .filter(application -> "platform".equals(application.getScope())
                        || apps.contains(application.getAppCode()))
                .map(PortalServiceImpl::toPortalApp)
                .collect(Collectors.toList()));
        Map<String, Object> kpi = new HashMap<>();
        kpi.put("decision", 0);
        kpi.put("agent", 0);
        kpi.put("running", 0);
        kpi.put("cost", "0.0");
        vo.setKpi(kpi);
        vo.setDecisions(Collections.emptyList());
        vo.setEvents(Collections.emptyList());
        return vo;
    }

    /**
     * 按菜单白名单推导租户可见应用，与登录菜单过滤口径一致：
     * 租户管理员不受「开通应用」二次裁剪，普通用户取「开通应用 ∩ 菜单白名单」。
     */
    private Set<String> tenantEnabledApps(Integer tenantId, TenantEntity tenant, boolean administrator,
                                          Set<String> applicationCodes) {
        if (tenantId == null || tenant == null) {
            return Collections.emptySet();
        }
        Set<Integer> menuIds = tenantMenuMapper.selectMenuIdsByTenantId(tenantId);
        if (CollUtil.isEmpty(menuIds)) {
            return Collections.emptySet();
        }
        Set<String> whitelistApps = menuMapper.selectBatchIds(menuIds).stream()
                .filter(menu -> !Boolean.TRUE.equals(menu.getInactive()))
                .map(MenuEntity::getApplicationCode)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toSet());
        if (administrator) {
            return whitelistApps;
        }
        return whitelistApps.stream().filter(applicationCodes::contains).collect(Collectors.toSet());
    }

    private static PortalAppVO toPortalApp(ApplicationEnum application) {
        PortalAppVO vo = new PortalAppVO();
        vo.setId(application.getCode());
        vo.setName(application.getPortalName());
        vo.setCode(application.getAppCode());
        vo.setApplicationCode(application.getAppCode());
        vo.setScope(application.getScope());
        vo.setGroup(application.getGroup());
        vo.setTarget(application.getTarget());
        vo.setFavorite(application.isFavorite());
        return vo;
    }
}
