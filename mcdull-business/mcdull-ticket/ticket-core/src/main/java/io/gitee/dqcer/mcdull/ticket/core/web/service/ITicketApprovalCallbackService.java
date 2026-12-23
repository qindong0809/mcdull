package io.gitee.dqcer.mcdull.ticket.core.web.service;

import io.gitee.dqcer.mcdull.workflow.api.model.dto.WorkflowEventDTO;

/**
 * Warm Flow 审批回调处理（仅审批，不改主流程引擎）。
 */
public interface ITicketApprovalCallbackService {

    /**
     * 处理审批回调事件，按 aggregateId + eventType 幂等；返回是否送达成功。
     */
    boolean onWorkflowEvent(WorkflowEventDTO dto);
}
