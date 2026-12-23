package io.gitee.dqcer.mcdull.ticket.core.web.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.framework.base.util.PageUtil;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.ticket.api.enums.TicketStatusEnum;
import io.gitee.dqcer.mcdull.ticket.core.domain.TicketFormSchema;
import io.gitee.dqcer.mcdull.ticket.core.domain.TicketStatusMachine;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketActionDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketAssignDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketCreateDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketQueryDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketResolveDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.ServiceCatalogEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketFormDataEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketFormVersionEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketStatusTransitionEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketTransitionVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketVO;
import io.gitee.dqcer.mcdull.ticket.core.web.manager.TicketPostCommitPublisher;
import io.gitee.dqcer.mcdull.ticket.core.web.manager.TicketSeqManager;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.ServiceCatalogMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketFormDataMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketFormVersionMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketStatusTransitionMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.service.ITicketService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 工单应用服务实现。
 *
 * <p>事务边界：每个命令仅修改 Ticket 聚合根（含内部状态时间线与表单数据），
 * 通过乐观锁 version 防止并发覆盖；跨服务 Feign（站内信/审批/Audit）在阶段四接入，
 * 一律置于事务提交后执行，不在事务内调用。</p>
 */
@Slf4j
@Service
public class TicketServiceImpl implements ITicketService {

    private static final String OPERATOR_TYPE_USER = "USER";

    @Resource
    private TicketMapper ticketMapper;

    @Resource
    private TicketSeqManager ticketSeqManager;

    @Resource
    private TicketStatusTransitionMapper transitionMapper;

    @Resource
    private TicketFormDataMapper formDataMapper;

    @Resource
    private ServiceCatalogMapper serviceCatalogMapper;

    @Resource
    private TicketFormVersionMapper formVersionMapper;

    @Resource
    private TicketPostCommitPublisher postCommitPublisher;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer create(TicketCreateDTO dto) {
        String tenantId = currentTenantId();
        Integer requesterId = UserContextHolder.userId();
        ServiceCatalogEntity service = serviceCatalogMapper.selectOne(
                Wrappers.<ServiceCatalogEntity>lambdaQuery()
                        .eq(ServiceCatalogEntity::getTenantId, tenantId)
                        .eq(ServiceCatalogEntity::getId, dto.getServiceId())
                        .eq(ServiceCatalogEntity::getInactive, false)
                        );
        if (service == null) {
            throw new BusinessException("ticket.service.not.found");
        }
        boolean approvalRequired = Integer.valueOf(1).equals(service.getApprovalRequired());
        Integer formVersionId = service.getDefaultFormVersionId();
        String schemaSnapshot = TicketFormSchema.emptySchema();
        if (formVersionId != null) {
            TicketFormVersionEntity version = formVersionMapper.selectOne(Wrappers.<TicketFormVersionEntity>lambdaQuery()
                    .eq(TicketFormVersionEntity::getId, formVersionId)
                    .eq(TicketFormVersionEntity::getTenantId, tenantId)
                    .eq(TicketFormVersionEntity::getStatus, "PUBLISHED"));
            if (version == null) {
                throw new BusinessException("ticket.form.version.not.found");
            }
            schemaSnapshot = version.getJsonSchema();
        }
        String typedDataJson = dto.getTypedDataJson() == null ? "{}" : dto.getTypedDataJson();
        TicketFormSchema.assertDataMatches(schemaSnapshot, typedDataJson);

        TicketEntity entity = new TicketEntity();
        entity.setTenantId(tenantId);
        entity.setTicketNo(ticketSeqManager.nextTicketNo(tenantId));
        entity.setServiceId(service.getId());
        entity.setTicketTypeId(service.getTicketTypeId());
        entity.setTitle(dto.getTitle());
        entity.setDescription(dto.getDescription());
        entity.setPriority(dto.getPriority() != null ? dto.getPriority() : service.getDefaultPriority());
        entity.setRequesterId(requesterId);
        entity.setStatus(TicketStatusMachine.initialStatus(approvalRequired).getCode());
        entity.setApprovalStatus(approvalRequired ? "PENDING" : "NOT_REQUIRED");
        entity.setFormVersionId(formVersionId == null ? 0 : formVersionId);
        entity.setVersion(0);
        LocalDateTime now = LocalDateTime.now();
        entity.setSubmittedAt(now);
        ticketMapper.insert(entity);

        // 冻结创建时表单 Schema 快照，保证历史工单在表单版本升级后仍可回放
        TicketFormDataEntity formData = new TicketFormDataEntity();
        formData.setTenantId(tenantId);
        formData.setTicketId(entity.getId());
        formData.setFormVersionId(entity.getFormVersionId());
        formData.setSchemaSnapshot(schemaSnapshot);
        formData.setTypedDataJson(typedDataJson);
        formDataMapper.insert(formData);

        recordTransition(entity.getId(), tenantId, "submit", null, entity.getStatus(),
                OPERATOR_TYPE_USER, String.valueOf(requesterId), null, now);
        postCommitPublisher.publishCreated(entity, service, approvalRequired);
        return entity.getId();
    }

    @Override
    public TicketVO getDetail(Integer id) {
        TicketEntity entity = requireTicket(id);
        return BeanUtil.toBean(entity, TicketVO.class);
    }

    @Override
    public PagedVO<TicketVO> getList(TicketQueryDTO dto) {
        LambdaQueryWrapper<TicketEntity> query = Wrappers.<TicketEntity>lambdaQuery()
                .eq(TicketEntity::getTenantId, currentTenantId())
                .eq(dto.getStatus() != null, TicketEntity::getStatus, dto.getStatus())
                .eq(dto.getPriority() != null, TicketEntity::getPriority, dto.getPriority())
                .eq(dto.getServiceId() != null, TicketEntity::getServiceId, dto.getServiceId())
                .eq(dto.getRequesterId() != null, TicketEntity::getRequesterId, dto.getRequesterId())
                .eq(dto.getAssigneeId() != null, TicketEntity::getAssigneeId, dto.getAssigneeId())
                .eq(dto.getAssigneeGroupId() != null, TicketEntity::getAssigneeGroupId, dto.getAssigneeGroupId())
                .orderByDesc(TicketEntity::getCreatedTime);
        Page<TicketEntity> page = ticketMapper.selectPage(new Page<>(dto.getPageNum(), dto.getPageSize()), query);
        List<TicketVO> list = page.getRecords().stream()
                .map(e -> BeanUtil.toBean(e, TicketVO.class))
                .collect(Collectors.toList());
        return PageUtil.toPage(list, page);
    }

    @Override
    public List<TicketTransitionVO> getTimeline(Integer id) {
        requireTicket(id);
        return transitionMapper.selectList(Wrappers.<TicketStatusTransitionEntity>lambdaQuery()
                        .eq(TicketStatusTransitionEntity::getTenantId, currentTenantId())
                        .eq(TicketStatusTransitionEntity::getTicketId, id)
                        .orderByAsc(TicketStatusTransitionEntity::getOccurredAt))
                .stream()
                .map(e -> BeanUtil.toBean(e, TicketTransitionVO.class))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void accept(Integer id, TicketActionDTO dto) {
        transition(id, TicketStatusEnum.PENDING_ACCEPTANCE, TicketStatusEnum.PENDING_ASSIGNMENT,
                "accept", dto.getReason(), false, e -> e.setAcceptedAt(LocalDateTime.now()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Integer id, TicketActionDTO dto) {
        requireReason(dto);
        transition(id, TicketStatusEnum.PENDING_ACCEPTANCE, TicketStatusEnum.REJECTED,
                "reject", dto.getReason(), false, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdraw(Integer id, TicketActionDTO dto) {
        TicketEntity ticket = requireTicket(id);
        ServiceCatalogEntity service = serviceCatalogMapper.selectOne(
                Wrappers.<ServiceCatalogEntity>lambdaQuery()
                        .eq(ServiceCatalogEntity::getTenantId, ticket.getTenantId())
                        .eq(ServiceCatalogEntity::getId, ticket.getServiceId()));
        if (service == null || !Integer.valueOf(1).equals(service.getAllowWithdraw())) {
            throw new BusinessException("ticket.withdraw.not.allowed");
        }
        requireReason(dto);
        if (!(TicketStatusEnum.PENDING_APPROVAL.getCode().equals(ticket.getStatus())
                || TicketStatusEnum.PENDING_ACCEPTANCE.getCode().equals(ticket.getStatus()))) {
            throw new BusinessException("ticket.status.transition.invalid");
        }
        transition(id, TicketStatusEnum.of(ticket.getStatus()),
                TicketStatusEnum.WITHDRAWN, "withdraw", dto.getReason(), false, null);
        postCommitPublisher.cancelApprovalAfterCommit(ticket, service);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assign(Integer id, TicketAssignDTO dto) {
        transition(id, TicketStatusEnum.PENDING_ASSIGNMENT, TicketStatusEnum.IN_PROGRESS,
                "assign", dto.getReason(), false,
                e -> {
                    e.setAssigneeGroupId(dto.getAssigneeGroupId());
                    e.setAssigneeId(dto.getAssigneeId());
                });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transfer(Integer id, TicketAssignDTO dto) {
        requireReason(dto.getReason());
        transition(id, TicketStatusEnum.IN_PROGRESS, TicketStatusEnum.IN_PROGRESS,
                "transfer", dto.getReason(), false,
                e -> {
                    e.setAssigneeGroupId(dto.getAssigneeGroupId());
                    e.setAssigneeId(dto.getAssigneeId());
                });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void suspend(Integer id, TicketActionDTO dto) {
        requireReason(dto);
        transition(id, TicketStatusEnum.IN_PROGRESS, TicketStatusEnum.SUSPENDED,
                "suspend", dto.getReason(), false, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resume(Integer id, TicketActionDTO dto) {
        transition(id, TicketStatusEnum.SUSPENDED, TicketStatusEnum.IN_PROGRESS,
                "resume", dto.getReason(), false, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resolve(Integer id, TicketResolveDTO dto) {
        requireReason(dto.getSolution());
        transition(id, TicketStatusEnum.IN_PROGRESS, TicketStatusEnum.PENDING_CONFIRMATION,
                "resolve", dto.getSolution(), false,
                e -> e.setResolvedAt(LocalDateTime.now()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirm(Integer id, TicketActionDTO dto) {
        transition(id, TicketStatusEnum.PENDING_CONFIRMATION, TicketStatusEnum.CLOSED,
                "confirm", dto.getReason(), false,
                e -> e.setClosedAt(LocalDateTime.now()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectToHandle(Integer id, TicketActionDTO dto) {
        requireReason(dto);
        transition(id, TicketStatusEnum.PENDING_CONFIRMATION, TicketStatusEnum.IN_PROGRESS,
                "rejectToHandle", dto.getReason(), false, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void close(Integer id, TicketActionDTO dto) {
        TicketEntity ticket = requireTicket(id);
        TicketStatusEnum from = TicketStatusEnum.of(ticket.getStatus());
        transition(id, from, TicketStatusEnum.CLOSED, "close", dto.getReason(), false,
                e -> e.setClosedAt(LocalDateTime.now()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reopen(Integer id, TicketActionDTO dto) {
        requireReason(dto);
        transition(id, TicketStatusEnum.CLOSED, TicketStatusEnum.IN_PROGRESS,
                "reopen", dto.getReason(), false, null);
    }

    @FunctionalInterface
    private interface TicketMutator {
        void mutate(TicketEntity entity);
    }

    private void transition(Integer id, TicketStatusEnum fromExpected, TicketStatusEnum to, String action,
                            String reason, boolean reasonRequired, TicketMutator mutator) {
        if (reasonRequired) {
            requireReason(reason);
        }
        TicketEntity ticket = requireTicket(id);
        if (!fromExpected.getCode().equals(ticket.getStatus())) {
            throw new BusinessException("ticket.status.transition.invalid");
        }
        TicketStatusMachine.assertTransition(fromExpected, to);
        String from = ticket.getStatus();
        TicketEntity update = new TicketEntity();
        update.setId(ticket.getId());
        update.setStatus(to.getCode());
        update.setVersion(ticket.getVersion());
        if (mutator != null) {
            mutator.mutate(update);
        }
        LambdaQueryWrapper<TicketEntity> wrapper = Wrappers.<TicketEntity>lambdaQuery()
                .eq(TicketEntity::getId, id)
                .eq(TicketEntity::getTenantId, currentTenantId())
                .eq(TicketEntity::getVersion, ticket.getVersion());
        if (ticketMapper.update(update, wrapper) <= 0) {
            throw new BusinessException("ticket.concurrent.conflict");
        }
        recordTransition(id, ticket.getTenantId(), action, from, to.getCode(),
                OPERATOR_TYPE_USER, String.valueOf(UserContextHolder.userId()), reason, LocalDateTime.now());
        ticket.setStatus(to.getCode());
        ticket.setVersion(ticket.getVersion() + 1);
        postCommitPublisher.publishTransition(ticket, action);
    }

    private void recordTransition(Integer ticketId, String tenantId, String action, String from, String to,
                                  String operatorType, String operatorId, String reason, LocalDateTime occurredAt) {
        TicketStatusTransitionEntity log = new TicketStatusTransitionEntity();
        log.setTenantId(tenantId);
        log.setTicketId(ticketId);
        log.setAction(action);
        log.setFromStatus(from);
        log.setToStatus(to);
        log.setOperatorType(operatorType);
        log.setOperatorId(operatorId);
        log.setReason(reason);
        log.setOccurredAt(occurredAt);
        transitionMapper.insert(log);
    }

    private TicketEntity requireTicket(Integer id) {
        TicketEntity entity = ticketMapper.selectOne(Wrappers.<TicketEntity>lambdaQuery()
                .eq(TicketEntity::getId, id)
                .eq(TicketEntity::getTenantId, currentTenantId())
                );
        if (entity == null) {
            throw new BusinessException("ticket.not.found");
        }
        return entity;
    }

    private void requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BusinessException("ticket.reason.required");
        }
    }

    private void requireReason(TicketActionDTO dto) {
        requireReason(dto == null ? null : dto.getReason());
    }

    private String currentTenantId() {
        Integer tenantId = UserContextHolder.current().getTenantId();
        if (tenantId == null) {
            throw new BusinessException("ticket.tenant.context.missing");
        }
        return String.valueOf(tenantId);
    }
}
