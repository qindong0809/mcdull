package io.gitee.dqcer.mcdull.ticket.core.web.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantContext;
import io.gitee.dqcer.mcdull.ticket.api.enums.TicketStatusEnum;
import io.gitee.dqcer.mcdull.ticket.core.domain.TicketStatusMachine;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketApprovalRefEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketIdempotencyEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketStatusTransitionEntity;
import io.gitee.dqcer.mcdull.ticket.core.web.manager.TicketPostCommitPublisher;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketApprovalRefMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketIdempotencyMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketStatusTransitionMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.service.ITicketApprovalCallbackService;
import io.gitee.dqcer.mcdull.workflow.api.enums.WorkflowStatusEnum;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.WorkflowEventDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Warm Flow 审批回调处理实现（Entry 入口由 ticket-bootstrap 的 Controller 承担）。
 *
 * <p>幂等键 = aggregateId + eventType（workflow outbox 主键未放入 DTO，at-least-once 投递），
 * 通过 tk_ticket_idempotency 唯一键去重；仅 PROCESS_COMPLETED 触发工单状态迁移，
 * Warm Flow 不直接修改工单主表。</p>
 */
@Slf4j
@Service
public class TicketApprovalCallbackServiceImpl implements ITicketApprovalCallbackService {

    private static final String EVENT_PROCESS_COMPLETED = "PROCESS_COMPLETED";
    private static final String EVENT_PROCESS_WITHDRAWN = "PROCESS_WITHDRAWN";
    private static final String COMMAND_TYPE = "WORKFLOW_CALLBACK";
    private static final String OPERATOR_TYPE_SYSTEM = "SYSTEM_TASK";

    @Resource
    private TicketIdempotencyMapper idempotencyMapper;

    @Resource
    private TicketApprovalRefMapper approvalRefMapper;

    @Resource
    private TicketMapper ticketMapper;

    @Resource
    private TicketStatusTransitionMapper transitionMapper;

    @Resource
    private TicketPostCommitPublisher postCommitPublisher;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean onWorkflowEvent(WorkflowEventDTO dto) {
        if (dto == null || dto.getAggregateId() == null || dto.getEventType() == null) {
            return true;
        }
        // 仅关心流程终态事件；其它事件（TASK_CREATED 等）无需处理，直接确认送达
        if (!EVENT_PROCESS_COMPLETED.equals(dto.getEventType())
                && !EVENT_PROCESS_WITHDRAWN.equals(dto.getEventType())) {
            return true;
        }
        // 路由层已基于 Same-Token 可信通道与透传 tid 绑定唯一租户上下文并切库；
        // flow_instance_id 全局唯一，反查关联用于校验租户一致性并取得 ticketId。
        String tenantId = TenantContext.currentTenantId();
        TicketApprovalRefEntity ref = approvalRefMapper.selectByFlowInstanceId(dto.getAggregateId());
        if (ref == null) {
            log.warn("ticket.callback.ref.not.found instanceId={} eventType={}", dto.getAggregateId(), dto.getEventType());
            return true;
        }
        if (!tenantId.equals(ref.getTenantId())) {
            log.error("ticket.callback.tenant.mismatch instanceId={} contextTenantId={} refTenantId={}",
                    dto.getAggregateId(), tenantId, ref.getTenantId());
            return true;
        }
        handleApprovalResult(dto, ref, tenantId);
        return true;
    }

    private void handleApprovalResult(WorkflowEventDTO dto, TicketApprovalRefEntity ref, String tenantId) {
        String idempotencyKey = dto.getAggregateId() + ":" + dto.getEventType();
        if (!claimIdempotency(tenantId, idempotencyKey)) {
            return;
        }
        TicketEntity ticket = ticketMapper.selectOne(Wrappers.<TicketEntity>lambdaQuery()
                .eq(TicketEntity::getId, ref.getTicketId())
                .eq(TicketEntity::getTenantId, tenantId)
                );
        if (ticket == null || !TicketStatusEnum.PENDING_APPROVAL.getCode().equals(ticket.getStatus())) {
            return;
        }

        String flowStatus = extractFlowStatus(dto.getPayloadJson());
        boolean approved = EVENT_PROCESS_COMPLETED.equals(dto.getEventType())
                && (WorkflowStatusEnum.APPROVED.getCode().equals(flowStatus)
                || WorkflowStatusEnum.COMPLETED.getCode().equals(flowStatus));
        TicketStatusEnum to = approved ? TicketStatusEnum.PENDING_ACCEPTANCE : TicketStatusEnum.REJECTED;
        TicketStatusMachine.assertTransition(TicketStatusEnum.PENDING_APPROVAL, to);

        TicketEntity update = new TicketEntity();
        update.setId(ticket.getId());
        update.setStatus(to.getCode());
        update.setApprovalStatus(approved ? "APPROVED" : "REJECTED");
        update.setVersion(ticket.getVersion());
        boolean updated = ticketMapper.update(update, Wrappers.<TicketEntity>lambdaQuery()
                .eq(TicketEntity::getId, ticket.getId())
                .eq(TicketEntity::getTenantId, tenantId)
                .eq(TicketEntity::getVersion, ticket.getVersion())) > 0;
        if (!updated) {
            throw new BusinessException("ticket.concurrent.conflict");
        }

        TicketStatusTransitionEntity logEntity = new TicketStatusTransitionEntity();
        logEntity.setTenantId(tenantId);
        logEntity.setTicketId(ticket.getId());
        logEntity.setAction("onApprovalResult");
        logEntity.setFromStatus(ticket.getStatus());
        logEntity.setToStatus(to.getCode());
        logEntity.setOperatorType(OPERATOR_TYPE_SYSTEM);
        logEntity.setOperatorId(dto.getAggregateId());
        logEntity.setOccurredAt(LocalDateTime.now());
        transitionMapper.insert(logEntity);

        ref.setApprovalStatus(approved ? "APPROVED" : "REJECTED");
        approvalRefMapper.updateById(ref);

        ticket.setStatus(to.getCode());
        ticket.setVersion(ticket.getVersion() + 1);
        postCommitPublisher.publishApprovalResult(ticket, approved);
    }

    private boolean claimIdempotency(String tenantId, String key) {
        TicketIdempotencyEntity entity = new TicketIdempotencyEntity();
        entity.setTenantId(tenantId);
        entity.setIdempotencyKey(key);
        entity.setCommandType(COMMAND_TYPE);
        try {
            return idempotencyMapper.insert(entity) > 0;
        } catch (DuplicateKeyException ex) {
            return false;
        }
    }

    private String extractFlowStatus(String payloadJson) {
        if (payloadJson == null || payloadJson.isBlank()) {
            return null;
        }
        try {
            JSONObject obj = JSON.parseObject(payloadJson);
            return obj == null ? null : obj.getString("flowStatus");
        } catch (Exception ex) {
            log.warn("ticket.callback.payload.parse.failed payload={}", payloadJson);
            return null;
        }
    }
}
