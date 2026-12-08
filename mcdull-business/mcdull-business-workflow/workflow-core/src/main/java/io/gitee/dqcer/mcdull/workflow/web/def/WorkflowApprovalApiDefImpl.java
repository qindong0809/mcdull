package io.gitee.dqcer.mcdull.workflow.web.def;

import cn.hutool.core.util.StrUtil;
import io.gitee.dqcer.mcdull.framework.base.constants.HttpHeaderConstants;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.workflow.api.enums.TaskActionEnum;
import io.gitee.dqcer.mcdull.workflow.api.model.common.BatchQueryResult;
import io.gitee.dqcer.mcdull.workflow.api.model.common.CursorPageVO;
import io.gitee.dqcer.mcdull.workflow.api.model.common.ProcessBusinessKey;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.ApprovalActionDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.ApprovalDiagramQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.ApprovalHistoryQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.ApprovalStatusQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.CancelApprovalDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.DefinitionQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.DefinitionVersionBatchDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.BusinessKeyBatchQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.DiagramQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.HandleTaskDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.StartApprovalDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.StartProcessDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.TodoCursorQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.ApprovalDiagramVO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.ApprovalStatusVO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.DefinitionVO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.DefinitionVersionVO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.DiagramVO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.HistoryVO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.LatestApprovalVO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.StartProcessResult;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.TaskHandleResult;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.TaskVO;
import io.gitee.dqcer.mcdull.workflow.api.service.WorkflowApprovalApi;
import io.gitee.dqcer.mcdull.workflow.core.application.WorkflowApplicationService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Primary;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

/**
 * 审批场景 provider。
 *
 * <p>所有场景接口统一委托 {@link WorkflowApplicationService}，保持逻辑单一来源。</p>
 *
 * @author dqcer
 * @since 2026-11-27
 */
@Slf4j
@Primary
@RestController
public class WorkflowApprovalApiDefImpl implements WorkflowApprovalApi {

    @Resource
    private WorkflowApplicationService workflowApplicationService;

    @Override
    public InnerResult<List<DefinitionVO>> batchGetDefinitions(DefinitionQueryDTO dto) {
        return InnerResult.success(workflowApplicationService.batchGetDefinitions(dto));
    }

    @Override
    public InnerResult<BatchQueryResult<String, DefinitionVersionVO>> batchGetDefinitionVersions(
            DefinitionVersionBatchDTO dto) {
        return InnerResult.success(workflowApplicationService.batchGetDefinitionVersions(dto));
    }

    @Override
    public InnerResult<List<DiagramVO>> batchGetDefinitionDiagrams(DiagramQueryDTO dto) {
        return InnerResult.success(workflowApplicationService.batchGetDiagrams(dto));
    }

    @Override
    public InnerResult<StartProcessResult> startApproval(StartApprovalDTO dto) {
        StartProcessDTO target = new StartProcessDTO();
        BeanUtils.copyProperties(dto, target);
        return InnerResult.success(workflowApplicationService.startProcess(target, this.feignRequestId()));
    }

    @Override
    public InnerResult<List<ApprovalStatusVO>> batchGetApprovalStatus(ApprovalStatusQueryDTO dto) {
        return InnerResult.success(workflowApplicationService.batchGetApprovalStatus(dto));
    }

    @Override
    public InnerResult<BatchQueryResult<ProcessBusinessKey, LatestApprovalVO>> batchGetLatestApprovals(
            BusinessKeyBatchQueryDTO dto) {
        return InnerResult.success(workflowApplicationService.batchGetLatestApprovals(dto));
    }

    @Override
    public InnerResult<TaskHandleResult> approve(ApprovalActionDTO dto) {
        return handleApproval(dto, TaskActionEnum.APPROVE.getCode());
    }

    @Override
    public InnerResult<TaskHandleResult> reject(ApprovalActionDTO dto) {
        return handleApproval(dto, TaskActionEnum.REJECT.getCode());
    }

    @Override
    public InnerResult<ApprovalStatusVO> cancelApproval(CancelApprovalDTO dto) {
        return InnerResult.success(workflowApplicationService.cancelApproval(dto));
    }

    @Override
    public InnerResult<List<HistoryVO>> getApprovalHistory(ApprovalHistoryQueryDTO dto) {
        return InnerResult.success(workflowApplicationService.getApprovalHistory(dto));
    }

    @Override
    public InnerResult<ApprovalDiagramVO> getApprovalDiagram(ApprovalDiagramQueryDTO dto) {
        return InnerResult.success(workflowApplicationService.getApprovalDiagram(dto));
    }

    @Override
    public InnerResult<CursorPageVO<TaskVO>> pageTodoTasks(TodoCursorQueryDTO dto) {
        return InnerResult.success(workflowApplicationService.pageTodoTasks(dto));
    }

    private InnerResult<TaskHandleResult> handleApproval(ApprovalActionDTO dto, String action) {
        HandleTaskDTO target = new HandleTaskDTO();
        BeanUtils.copyProperties(dto, target);
        target.setAction(action);
        return InnerResult.success(workflowApplicationService.handleTask(target));
    }

    private String feignRequestId() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest servletRequest = attributes.getRequest();
            String feignRequestId = servletRequest.getHeader(HttpHeaderConstants.FEIGN_REQUEST_ID_HEADER);
            if (feignRequestId != null) {
                return feignRequestId;
            }
        }
        LogHelp.error(log, "get header param [{}] failed", HttpHeaderConstants.FEIGN_REQUEST_ID_HEADER);
        return null;
    }
}
