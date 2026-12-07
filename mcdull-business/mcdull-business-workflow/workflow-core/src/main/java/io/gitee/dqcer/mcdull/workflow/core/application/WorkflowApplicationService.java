package io.gitee.dqcer.mcdull.workflow.core.application;

import io.gitee.dqcer.mcdull.workflow.api.model.common.BatchQueryResult;
import io.gitee.dqcer.mcdull.workflow.api.model.common.BatchResult;
import io.gitee.dqcer.mcdull.workflow.api.model.common.CursorPageVO;
import io.gitee.dqcer.mcdull.workflow.api.model.common.ProcessBusinessKey;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.BatchHandleTaskDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.BatchStartProcessDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.ApprovalDiagramQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.ApprovalHistoryQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.ApprovalStatusQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.BusinessKeyBatchQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.CancelApprovalDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.DefinitionQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.DefinitionVersionBatchDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.DiagramQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.HandleTaskDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.HistoryBatchQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.StartProcessDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.TaskBatchQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.TodoCountBatchDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.TodoCursorQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.ApprovalDiagramVO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.ApprovalStatusVO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.DefinitionVO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.DefinitionVersionVO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.DiagramVO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.HistoryVO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.InstanceStatusVO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.LatestApprovalVO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.StartProcessResult;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.TaskHandleResult;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.TaskVO;
import io.gitee.dqcer.mcdull.workflow.api.model.vo.TodoCountVO;

import java.util.List;

/**
 * workflow facade 用例层。provider 与 UI 层共用，保证逻辑单一来源。
 *
 * @author dqcer
 * @since 2026-11-21
 */
public interface WorkflowApplicationService {

    List<DefinitionVO> batchGetDefinitions(DefinitionQueryDTO dto);

    BatchQueryResult<String, DefinitionVersionVO> batchGetDefinitionVersions(DefinitionVersionBatchDTO dto);

    List<DiagramVO> batchGetDiagrams(DiagramQueryDTO dto);

    /**
     * @param requestId 幂等键，由入口适配层从请求头提取；无幂等诉求时传 null
     */
    StartProcessResult startProcess(StartProcessDTO dto, String requestId);

    BatchQueryResult<ProcessBusinessKey, InstanceStatusVO> batchGetInstanceStatuses(BusinessKeyBatchQueryDTO dto);

    CursorPageVO<TaskVO> pageTodoTasks(TodoCursorQueryDTO dto);

    TaskHandleResult handleTask(HandleTaskDTO dto);

    List<ApprovalStatusVO> batchGetApprovalStatus(ApprovalStatusQueryDTO dto);

    List<HistoryVO> getApprovalHistory(ApprovalHistoryQueryDTO dto);

    ApprovalStatusVO cancelApproval(CancelApprovalDTO dto);

    ApprovalDiagramVO getApprovalDiagram(ApprovalDiagramQueryDTO dto);

    BatchQueryResult<ProcessBusinessKey, LatestApprovalVO> batchGetLatestApprovals(BusinessKeyBatchQueryDTO dto);
}
