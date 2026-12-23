package io.gitee.dqcer.mcdull.ticket.web.controller;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.ticket.core.web.service.ITicketApprovalCallbackService;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.WorkflowEventDTO;
import io.gitee.dqcer.mcdull.workflow.api.service.def.WorkflowCallbackApiDef;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.RestController;

/**
 * Warm Flow 审批事件回调入口（Ticket 侧仅消费审批终态事件，不改工单主流程）。
 *
 * <p>路径 /inner/workflow/callback 由 WorkflowConstant 提供，Same-Token 鉴权由
 * starter-security 的 AuthSessionFilter 统一处理；幂等由回调服务按 aggregateId + eventType 保证。</p>
 */
@RestController
public class TicketWorkflowCallbackController implements WorkflowCallbackApiDef {

    @Resource
    private ITicketApprovalCallbackService callbackService;

    @Override
    public InnerResult<Boolean> onWorkflowEvent(WorkflowEventDTO dto) {
        return InnerResult.success(callbackService.onWorkflowEvent(dto));
    }
}
