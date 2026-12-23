package io.gitee.dqcer.mcdull.ticket.core.web.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.ServiceCatalogEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.ServiceCategoryEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.ServiceCatalogVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.ServiceCategoryVO;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.ServiceCatalogMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.ServiceCategoryMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.service.IServiceCatalogService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 服务目录查询服务实现（租户/启用状态过滤，不跨租户泄露）。
 */
@Service
public class ServiceCatalogServiceImpl implements IServiceCatalogService {

    @Resource
    private ServiceCategoryMapper categoryMapper;

    @Resource
    private ServiceCatalogMapper catalogMapper;

    @Override
    public List<ServiceCategoryVO> listCategories() {
        return categoryMapper.selectList(Wrappers.<ServiceCategoryEntity>lambdaQuery()
                        .eq(ServiceCategoryEntity::getTenantId, currentTenantId())
                        .eq(ServiceCategoryEntity::getInactive, false)
                        .orderByAsc(ServiceCategoryEntity::getSort))
                .stream()
                .map(e -> BeanUtil.toBean(e, ServiceCategoryVO.class))
                .collect(Collectors.toList());
    }

    @Override
    public List<ServiceCatalogVO> listServices(Integer categoryId) {
        LambdaQueryWrapper<ServiceCatalogEntity> query = Wrappers.<ServiceCatalogEntity>lambdaQuery()
                .eq(ServiceCatalogEntity::getTenantId, currentTenantId())
                .eq(ServiceCatalogEntity::getInactive, false)
                .eq(categoryId != null, ServiceCatalogEntity::getCategoryId, categoryId)
                .orderByAsc(ServiceCatalogEntity::getSort);
        return catalogMapper.selectList(query).stream()
                .map(e -> {
                    ServiceCatalogVO vo = BeanUtil.toBean(e, ServiceCatalogVO.class);
                    vo.setApprovalRequired(Integer.valueOf(1).equals(e.getApprovalRequired()));
                    vo.setAllowWithdraw(!Integer.valueOf(0).equals(e.getAllowWithdraw()));
                    return vo;
                })
                .collect(Collectors.toList());
    }

    private String currentTenantId() {
        Integer tenantId = UserContextHolder.current().getTenantId();
        return tenantId == null ? "" : String.valueOf(tenantId);
    }
}
