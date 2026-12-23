package io.gitee.dqcer.mcdull.ticket.core.web.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.ServiceCatalogDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.ServiceCategoryDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.ServiceCatalogEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.ServiceCategoryEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.ServiceCatalogVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.ServiceCategoryVO;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.ServiceCatalogMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.ServiceCategoryMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.service.IServiceCatalogConfigService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 服务目录配置服务实现（每个命令只修改一个配置聚合根）。
 */
@Service
public class ServiceCatalogConfigServiceImpl implements IServiceCatalogConfigService {

    @Resource
    private ServiceCategoryMapper categoryMapper;

    @Resource
    private ServiceCatalogMapper catalogMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer saveCategory(ServiceCategoryDTO dto) {
        String tenantId = currentTenantId();
        ServiceCategoryEntity entity;
        if (dto.getId() != null) {
            entity = categoryMapper.selectOne(Wrappers.<ServiceCategoryEntity>lambdaQuery()
                    .eq(ServiceCategoryEntity::getId, dto.getId())
                    .eq(ServiceCategoryEntity::getTenantId, tenantId));
            if (entity == null) {
                throw new BusinessException("ticket.category.not.found");
            }
        } else {
            if (categoryMapper.selectOne(Wrappers.<ServiceCategoryEntity>lambdaQuery()
                    .eq(ServiceCategoryEntity::getTenantId, tenantId)
                    .eq(ServiceCategoryEntity::getCategoryCode, dto.getCategoryCode())) != null) {
                throw new BusinessException("ticket.category.code.exists");
            }
            entity = new ServiceCategoryEntity();
            entity.setTenantId(tenantId);
            entity.setCategoryCode(dto.getCategoryCode());
        }
        entity.setCategoryName(dto.getCategoryName());
        entity.setParentId(dto.getParentId() == null ? 0 : dto.getParentId());
        entity.setIcon(dto.getIcon());
        entity.setSort(dto.getSort() == null ? 0 : dto.getSort());
        if (entity.getId() == null) {
            categoryMapper.insert(entity);
        } else {
            categoryMapper.updateById(entity);
        }
        return entity.getId();
    }

    @Override
    public List<ServiceCategoryVO> listCategoriesForAdmin() {
        return categoryMapper.selectList(Wrappers.<ServiceCategoryEntity>lambdaQuery()
                        .eq(ServiceCategoryEntity::getTenantId, currentTenantId())
                        .orderByAsc(ServiceCategoryEntity::getSort))
                .stream().map(e -> BeanUtil.toBean(e, ServiceCategoryVO.class)).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer saveService(ServiceCatalogDTO dto) {
        String tenantId = currentTenantId();
        ServiceCategoryEntity category = categoryMapper.selectOne(Wrappers.<ServiceCategoryEntity>lambdaQuery()
                .eq(ServiceCategoryEntity::getId, dto.getCategoryId())
                .eq(ServiceCategoryEntity::getTenantId, tenantId)
                .eq(ServiceCategoryEntity::getInactive, false));
        if (category == null) {
            throw new BusinessException("ticket.category.not.found");
        }
        ServiceCatalogEntity entity;
        if (dto.getId() != null) {
            entity = catalogMapper.selectOne(Wrappers.<ServiceCatalogEntity>lambdaQuery()
                    .eq(ServiceCatalogEntity::getId, dto.getId())
                    .eq(ServiceCatalogEntity::getTenantId, tenantId));
            if (entity == null) {
                throw new BusinessException("ticket.service.not.found");
            }
        } else {
            if (catalogMapper.selectOne(Wrappers.<ServiceCatalogEntity>lambdaQuery()
                    .eq(ServiceCatalogEntity::getTenantId, tenantId)
                    .eq(ServiceCatalogEntity::getServiceCode, dto.getServiceCode())) != null) {
                throw new BusinessException("ticket.service.code.exists");
            }
            entity = new ServiceCatalogEntity();
            entity.setTenantId(tenantId);
            entity.setServiceCode(dto.getServiceCode());
        }
        entity.setServiceName(dto.getServiceName());
        entity.setServiceDescription(dto.getServiceDescription());
        entity.setIcon(dto.getIcon());
        entity.setCategoryId(dto.getCategoryId());
        entity.setTicketTypeId(dto.getTicketTypeId());
        entity.setDefaultFormVersionId(dto.getDefaultFormVersionId());
        entity.setDefaultGroupId(dto.getDefaultGroupId());
        entity.setDefaultSlaPolicyId(dto.getDefaultSlaPolicyId());
        entity.setDefaultPriority(dto.getDefaultPriority());
        entity.setApprovalRequired(Boolean.TRUE.equals(dto.getApprovalRequired()) ? 1 : 0);
        entity.setAllowWithdraw(dto.getAllowWithdraw() == null || dto.getAllowWithdraw() ? 1 : 0);
        entity.setApplicationInstruction(dto.getApplicationInstruction());
        entity.setRequiredMaterials(dto.getRequiredMaterials());
        entity.setVisibilityConfig(dto.getVisibilityConfig());
        entity.setSort(dto.getSort() == null ? 0 : dto.getSort());
        if (entity.getId() == null) {
            catalogMapper.insert(entity);
        } else {
            catalogMapper.updateById(entity);
        }
        return entity.getId();
    }

    @Override
    public List<ServiceCatalogVO> listServicesForAdmin(Integer categoryId) {
        LambdaQueryWrapper<ServiceCatalogEntity> query = Wrappers.<ServiceCatalogEntity>lambdaQuery()
                .eq(ServiceCatalogEntity::getTenantId, currentTenantId())
                .eq(categoryId != null, ServiceCatalogEntity::getCategoryId, categoryId)
                .orderByAsc(ServiceCatalogEntity::getSort);
        return catalogMapper.selectList(query).stream().map(e -> {
            ServiceCatalogVO vo = BeanUtil.toBean(e, ServiceCatalogVO.class);
            vo.setApprovalRequired(Integer.valueOf(1).equals(e.getApprovalRequired()));
            vo.setAllowWithdraw(!Integer.valueOf(0).equals(e.getAllowWithdraw()));
            return vo;
        }).collect(Collectors.toList());
    }

    private String currentTenantId() {
        Integer tenantId = UserContextHolder.current().getTenantId();
        if (tenantId == null) {
            throw new BusinessException("ticket.tenant.context.missing");
        }
        return String.valueOf(tenantId);
    }
}
