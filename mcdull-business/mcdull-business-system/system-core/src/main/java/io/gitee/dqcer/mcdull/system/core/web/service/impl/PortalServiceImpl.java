package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.system.core.model.entity.TenantEntity;
import io.gitee.dqcer.mcdull.system.core.model.enums.ApplicationEnum;
import io.gitee.dqcer.mcdull.system.core.model.vo.PortalAppVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.PortalOverviewVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.TenantVO;
import io.gitee.dqcer.mcdull.system.core.web.mapper.TenantMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.IPortalService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class PortalServiceImpl implements IPortalService {

    @Resource
    private TenantMapper tenantMapper;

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
        Set<String> apps = entity == null || entity.getApplicationCode() == null
                ? Collections.emptySet()
                : new HashSet<>(JSON.parseArray(entity.getApplicationCode(), String.class));
        List<String> queriedPermissions = StpUtil.getPermissionList();
        List<String> permissionList = CollUtil.isEmpty(queriedPermissions)
                ? Collections.emptyList() : queriedPermissions;
        boolean administrator = UserContextHolder.isAdmin()
                || CollUtil.contains(permissionList, GlobalConstant.ALL_CODE);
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
