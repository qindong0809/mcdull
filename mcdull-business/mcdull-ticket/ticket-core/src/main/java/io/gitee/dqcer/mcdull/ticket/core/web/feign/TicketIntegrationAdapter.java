package io.gitee.dqcer.mcdull.ticket.core.web.feign;

import io.gitee.dqcer.mcdull.assistant.api.model.dto.TicketAdviceQueryDTO;
import io.gitee.dqcer.mcdull.assistant.api.model.vo.AssistantAdviceVO;
import io.gitee.dqcer.mcdull.assistant.api.service.AssistantAdviceApi;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.api.model.dto.AuditRecordSaveDTO;
import io.gitee.dqcer.mcdull.system.api.model.dto.StationMessageSendDTO;
import io.gitee.dqcer.mcdull.system.api.service.AuditApi;
import io.gitee.dqcer.mcdull.system.api.service.StationMessageApi;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.CancelApprovalDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.StartApprovalDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.StartProcessResult;
import io.gitee.dqcer.mcdull.workflow.api.service.WorkflowApprovalApi;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 跨服务集成适配（Entry 层）。
 *
 * <p>所有调用均为事务提交后的正常同步 Feign（best-effort，无 Outbox）：
 * 下游异常只记录日志、不抛出，避免回滚已提交的工单主事务。幂等由调用方传入的
 * {@code dataId} / {@code businessId} 与 workflow 请求幂等键保证。</p>
 */
@Slf4j
@Component
public class TicketIntegrationAdapter {

    @Resource
    private WorkflowApprovalApi workflowApprovalApi;

    @Resource
    private StationMessageApi stationMessageApi;

    @Resource
    private AuditApi auditApi;

    @Resource
    private AssistantAdviceApi assistantAdviceApi;

    /**
     * 启动 Warm Flow 审批（仅审批，不改工单主表）。
     */
    public StartProcessResult startApproval(StartApprovalDTO dto) {
        try {
            InnerResult<StartProcessResult> result = workflowApprovalApi.startApproval(dto);
            if (result == null || !result.isOk() || result.getData() == null) {
                log.error("ticket.approval.start.failed businessId={} result={}", dto.getBusinessId(), result);
                return null;
            }
            return result.getData();
        } catch (Exception ex) {
            log.error("ticket.approval.start.error businessId={}", dto.getBusinessId(), ex);
            return null;
        }
    }

    /**
     * 撤回 Warm Flow 审批（工单撤回时调用）。
     */
    public void cancelApproval(CancelApprovalDTO dto) {
        try {
            InnerResult<?> result = workflowApprovalApi.cancelApproval(dto);
            if (result == null || !result.isOk()) {
                log.error("ticket.approval.cancel.failed businessId={} result={}", dto.getBusinessId(), result);
            }
        } catch (Exception ex) {
            log.error("ticket.approval.cancel.error businessId={}", dto.getBusinessId(), ex);
        }
    }

    /**
     * 发送站内信（dataId 幂等，重复通知不重复落库）。
     */
    public void sendMessage(StationMessageSendDTO dto) {
        try {
            InnerResult<Boolean> result = stationMessageApi.send(dto);
            if (result == null || !result.isOk()) {
                log.error("ticket.message.send.failed dataId={} result={}", dto.getDataId(), result);
            }
        } catch (Exception ex) {
            log.error("ticket.message.send.error dataId={}", dto.getDataId(), ex);
        }
    }

    /**
     * 上报审计（一致性缺口已评审接受：失败不回滚主事务）。
     */
    public void reportAudit(AuditRecordSaveDTO dto) {
        try {
            InnerResult<Integer> result = auditApi.save(dto);
            if (result == null || !result.isOk()) {
                log.error("ticket.audit.report.failed catalogCode={} result={}", dto.getCatalogCode(), result);
            }
        } catch (Exception ex) {
            log.error("ticket.audit.report.error catalogCode={}", dto.getCatalogCode(), ex);
        }
    }

    /**
     * 获取 AI 处理建议（只读、仅建议，best-effort；返回 null 表示 AI 不可用）。
     */
    public AssistantAdviceVO suggest(TicketAdviceQueryDTO dto) {
        try {
            InnerResult<AssistantAdviceVO> result = assistantAdviceApi.suggest(dto);
            if (result == null || !result.isOk() || result.getData() == null) {
                log.warn("ticket.assistant.suggest.failed ticketId={} result={}", dto.getTicketId(), result);
                return null;
            }
            return result.getData();
        } catch (Exception ex) {
            log.warn("ticket.assistant.suggest.error ticketId={}", dto.getTicketId(), ex);
            return null;
        }
    }
}
