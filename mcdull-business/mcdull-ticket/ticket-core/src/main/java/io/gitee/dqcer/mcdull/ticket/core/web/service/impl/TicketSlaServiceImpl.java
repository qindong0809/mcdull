package io.gitee.dqcer.mcdull.ticket.core.web.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.ticket.api.enums.SlaStatusEnum;
import io.gitee.dqcer.mcdull.ticket.core.domain.TicketSlaCalculator;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketSlaPolicyDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketSlaPolicyEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketSlaRecordEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketSlaMonitorVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketSlaPolicyVO;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketSlaPolicyMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketSlaRecordMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.service.ITicketSlaService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * SLA 策略与监控实现（策略版本化，监控按自然时间即时计算状态）。
 */
@Service
public class TicketSlaServiceImpl implements ITicketSlaService {

    private static final long WARNING_MINUTES = 30L;

    @Resource
    private TicketSlaPolicyMapper policyMapper;

    @Resource
    private TicketSlaRecordMapper slaRecordMapper;

    @Resource
    private TicketMapper ticketMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer savePolicy(TicketSlaPolicyDTO dto) {
        String tenantId = currentTenantId();
        TicketSlaPolicyEntity entity;
        if (dto.getId() != null) {
            entity = policyMapper.selectOne(Wrappers.<TicketSlaPolicyEntity>lambdaQuery()
                    .eq(TicketSlaPolicyEntity::getId, dto.getId())
                    .eq(TicketSlaPolicyEntity::getTenantId, tenantId));
            if (entity == null) {
                throw new BusinessException("ticket.sla.policy.not.found");
            }
        } else {
            entity = new TicketSlaPolicyEntity();
            entity.setTenantId(tenantId);
            entity.setCode(dto.getCode());
            entity.setVersion(1);
            entity.setCalendarMode("NATURAL");
        }
        entity.setName(dto.getName());
        entity.setResponseMinutes(dto.getResponseMinutes());
        entity.setResolutionMinutes(dto.getResolutionMinutes());
        entity.setServiceId(dto.getServiceId());
        entity.setTicketTypeId(dto.getTicketTypeId());
        entity.setPriority(dto.getPriority());
        if (entity.getId() == null) {
            policyMapper.insert(entity);
        } else {
            policyMapper.updateById(entity);
        }
        return entity.getId();
    }

    @Override
    public List<TicketSlaPolicyVO> listPolicies() {
        return policyMapper.selectList(Wrappers.<TicketSlaPolicyEntity>lambdaQuery()
                        .eq(TicketSlaPolicyEntity::getTenantId, currentTenantId())
                        .orderByDesc(TicketSlaPolicyEntity::getVersion))
                .stream().map(e -> BeanUtil.toBean(e, TicketSlaPolicyVO.class)).collect(Collectors.toList());
    }

    @Override
    public List<TicketSlaMonitorVO> monitor() {
        String tenantId = currentTenantId();
        LocalDateTime now = LocalDateTime.now();
        List<TicketSlaMonitorVO> result = new ArrayList<>();
        List<TicketSlaRecordEntity> records = slaRecordMapper.selectList(Wrappers.<TicketSlaRecordEntity>lambdaQuery()
                .eq(TicketSlaRecordEntity::getTenantId, tenantId)
                .ne(TicketSlaRecordEntity::getSlaStatus, SlaStatusEnum.COMPLETED.getCode()));
        for (TicketSlaRecordEntity record : records) {
            TicketEntity ticket = ticketMapper.selectOne(Wrappers.<TicketEntity>lambdaQuery()
                    .eq(TicketEntity::getId, record.getTicketId())
                    .eq(TicketEntity::getTenantId, tenantId));
            if (ticket == null) continue;
            SlaStatusEnum status = TicketSlaCalculator.status(
                    SlaStatusEnum.PAUSED.getCode().equals(record.getSlaStatus()),
                    now, record.getResponseDeadline(), record.getResolveDeadline(),
                    record.getFirstResponseAt(), null, WARNING_MINUTES);
            TicketSlaMonitorVO vo = new TicketSlaMonitorVO();
            vo.setTicketId(ticket.getId());
            vo.setTicketNo(ticket.getTicketNo());
            vo.setTitle(ticket.getTitle());
            vo.setStatus(ticket.getStatus());
            vo.setSlaStatus(status.getCode());
            vo.setResponseDeadline(record.getResponseDeadline());
            vo.setResolveDeadline(record.getResolveDeadline());
            vo.setElapsedMinutes(record.getElapsedMinutes());
            result.add(vo);
        }
        return result;
    }

    private String currentTenantId() {
        Integer tenantId = UserContextHolder.current().getTenantId();
        if (tenantId == null) {
            throw new BusinessException("ticket.tenant.context.missing");
        }
        return String.valueOf(tenantId);
    }
}
