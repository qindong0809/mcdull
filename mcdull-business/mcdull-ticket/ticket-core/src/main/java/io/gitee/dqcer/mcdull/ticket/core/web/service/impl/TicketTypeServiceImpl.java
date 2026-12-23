package io.gitee.dqcer.mcdull.ticket.core.web.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketTypeDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketTypeEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketTypeVO;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketTypeMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.service.ITicketTypeService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 工单类型配置服务实现。
 */
@Service
public class TicketTypeServiceImpl implements ITicketTypeService {

    @Resource
    private TicketTypeMapper ticketTypeMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer save(TicketTypeDTO dto) {
        String tenantId = currentTenantId();
        TicketTypeEntity entity;
        if (dto.getId() != null) {
            entity = ticketTypeMapper.selectOne(Wrappers.<TicketTypeEntity>lambdaQuery()
                    .eq(TicketTypeEntity::getId, dto.getId())
                    .eq(TicketTypeEntity::getTenantId, tenantId));
            if (entity == null) {
                throw new BusinessException("ticket.type.not.found");
            }
        } else {
            if (ticketTypeMapper.selectOne(Wrappers.<TicketTypeEntity>lambdaQuery()
                    .eq(TicketTypeEntity::getTenantId, tenantId)
                    .eq(TicketTypeEntity::getCode, dto.getCode())) != null) {
                throw new BusinessException("ticket.type.code.exists");
            }
            entity = new TicketTypeEntity();
            entity.setTenantId(tenantId);
            entity.setCode(dto.getCode());
        }
        entity.setName(dto.getName());
        entity.setApprovalRequired(Boolean.TRUE.equals(dto.getApprovalRequired()) ? 1 : 0);
        entity.setDefaultFormVersionId(dto.getDefaultFormVersionId());
        entity.setDefaultGroupId(dto.getDefaultGroupId());
        entity.setDefaultSlaPolicyId(dto.getDefaultSlaPolicyId());
        entity.setSort(dto.getSort() == null ? 0 : dto.getSort());
        if (entity.getId() == null) {
            ticketTypeMapper.insert(entity);
        } else {
            ticketTypeMapper.updateById(entity);
        }
        return entity.getId();
    }

    @Override
    public List<TicketTypeVO> list() {
        return ticketTypeMapper.selectList(Wrappers.<TicketTypeEntity>lambdaQuery()
                        .eq(TicketTypeEntity::getTenantId, currentTenantId())
                        .orderByAsc(TicketTypeEntity::getSort))
                .stream().map(e -> {
                    TicketTypeVO vo = BeanUtil.toBean(e, TicketTypeVO.class);
                    vo.setApprovalRequired(Integer.valueOf(1).equals(e.getApprovalRequired()));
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
