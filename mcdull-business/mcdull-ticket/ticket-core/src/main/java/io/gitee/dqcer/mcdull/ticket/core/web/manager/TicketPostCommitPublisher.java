package io.gitee.dqcer.mcdull.ticket.core.web.manager;

import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.system.api.model.dto.AuditRecordSaveDTO;
import io.gitee.dqcer.mcdull.system.api.model.dto.StationMessageSendDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.ServiceCatalogEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketApprovalRefEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketEntity;
import io.gitee.dqcer.mcdull.ticket.core.web.feign.TicketIntegrationAdapter;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketApprovalRefMapper;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.CancelApprovalDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.StartApprovalDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.StartProcessResult;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * 事务提交后同步发布器（Manager 层）。
 *
 * <p>所有跨服务 Feign（审批启动/取消、站内信、Audit）均通过 {@code afterCommit}
 * 在正常事务提交后执行，best-effort，失败不回滚已提交的工单主事务；
 * 幂等由调用方提供的 dataId / businessId 保证。这是决策 2.5「无 Outbox」的落地。</p>
 */
@Slf4j
@Component
public class TicketPostCommitPublisher {

    private static final String APP_CODE = "ticket";

    @Resource
    private TicketIntegrationAdapter integrationAdapter;

    @Resource
    private TicketApprovalRefMapper approvalRefMapper;

    public void publishCreated(TicketEntity ticket, ServiceCatalogEntity service, boolean approvalRequired) {
        afterCommit(() -> {
            if (approvalRequired) {
                startApproval(ticket, service);
            }
            sendMessage(ticket.getTenantId(), ticket.getRequesterId(),
                    "ticket:created:" + ticket.getId(),
                    "工单提交成功", "工单 " + ticket.getTicketNo() + " 已提交，状态：" + ticket.getStatus());
            reportAudit(ticket.getTenantId(), ticket.getId(), ticket.getTicketNo(),
                    "ticket:create", 1, "提交工单 " + ticket.getTicketNo());
        });
    }

    /** 工单撤回时取消可能已启动的 Warm Flow 审批（提交后执行）。 */
    public void cancelApprovalAfterCommit(TicketEntity ticket, ServiceCatalogEntity service) {
        if (!Integer.valueOf(1).equals(service.getApprovalRequired())) {
            return;
        }
        afterCommit(() -> {
            CancelApprovalDTO dto = new CancelApprovalDTO();
            dto.setCode(flowCode(service));
            dto.setBusinessId(String.valueOf(ticket.getId()));
            dto.setOperatorId(String.valueOf(UserContextHolder.userId()));
            dto.setSourceSystem(APP_CODE);
            integrationAdapter.cancelApproval(dto);
        });
    }

    public void publishTransition(TicketEntity ticket, String action) {
        afterCommit(() -> {
            sendMessage(ticket.getTenantId(), ticket.getRequesterId(),
                    "ticket:" + action + ":" + ticket.getId() + ":" + ticket.getVersion(),
                    "工单状态变更", "工单 " + ticket.getTicketNo() + " 状态已变更为 " + ticket.getStatus());
            reportAudit(ticket.getTenantId(), ticket.getId(), ticket.getTicketNo(),
                    "ticket:" + action, 2, "工单 " + ticket.getTicketNo() + " 执行 " + action);
        });
    }

    public void publishApprovalResult(TicketEntity ticket, boolean approved) {
        afterCommit(() -> {
            sendMessage(ticket.getTenantId(), ticket.getRequesterId(),
                    "ticket:approval:" + (approved ? "approved" : "rejected") + ":" + ticket.getId(),
                    approved ? "审批通过" : "审批驳回",
                    "工单 " + ticket.getTicketNo() + (approved ? " 审批通过，进入待受理" : " 审批驳回"));
            reportAudit(ticket.getTenantId(), ticket.getId(), ticket.getTicketNo(),
                    "ticket:approval:callback", 2, "工单 " + ticket.getTicketNo() + " 审批回调");
        });
    }

    private void startApproval(TicketEntity ticket, ServiceCatalogEntity service) {
        StartApprovalDTO dto = new StartApprovalDTO();
        dto.setFlowCode(flowCode(service));
        dto.setBusinessId(String.valueOf(ticket.getId()));
        dto.setOperatorId(String.valueOf(ticket.getRequesterId()));
        dto.setSourceSystem(APP_CODE);
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("businessTitle", ticket.getTitle());
        attributes.put("businessNo", ticket.getTicketNo());
        dto.setAttributes(attributes);
        StartProcessResult result = integrationAdapter.startApproval(dto);
        if (result == null || result.getInstanceId() == null) {
            log.warn("ticket.approval.start.skipped ticketId={} flowCode={}", ticket.getId(), dto.getFlowCode());
            return;
        }
        TicketApprovalRefEntity ref = new TicketApprovalRefEntity();
        ref.setTenantId(ticket.getTenantId());
        ref.setTicketId(ticket.getId());
        ref.setFlowInstanceId(String.valueOf(result.getInstanceId()));
        ref.setApprovalStatus("PENDING");
        approvalRefMapper.insert(ref);
    }

    private String flowCode(ServiceCatalogEntity service) {
        return APP_CODE + "_" + service.getServiceCode();
    }

    private void sendMessage(String tenantId, Integer receiverUserId, String dataId, String title, String content) {
        if (receiverUserId == null) return;
        StationMessageSendDTO dto = new StationMessageSendDTO();
        dto.setReceiverUserId(receiverUserId);
        dto.setDataId(dataId);
        dto.setTitle(title);
        dto.setContent(content);
        integrationAdapter.sendMessage(dto);
    }

    private void reportAudit(String tenantId, Integer ticketId, String ticketNo,
                             String catalogCode, int operation, String comment) {
        Integer operatorId = UserContextHolder.userId();
        if (operatorId == null) return;
        AuditRecordSaveDTO dto = new AuditRecordSaveDTO();
        dto.setApplicationCode(APP_CODE);
        dto.setCatalogCode(catalogCode);
        dto.setOperation(operation);
        dto.setBizIndex(ticketNo);
        dto.setBizId(Math.toIntExact(ticketId));
        dto.setComment(comment);
        dto.setOperatorId(operatorId);
        dto.setOperator(String.valueOf(operatorId));
        dto.setOperationTime(new Date());
        integrationAdapter.reportAudit(dto);
    }

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
