package io.gitee.dqcer.mcdull.workflow.api.service.def;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.workflow.api.constants.WorkflowConstant;
import io.gitee.dqcer.mcdull.workflow.api.model.common.BatchQueryResult;
import io.gitee.dqcer.mcdull.workflow.api.model.common.CursorPageVO;
import io.gitee.dqcer.mcdull.workflow.api.model.common.ProcessBusinessKey;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.ApprovalActionDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.ApprovalDiagramQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.ApprovalHistoryQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.ApprovalStatusQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.BusinessKeyBatchQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.CancelApprovalDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.DefinitionQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.DefinitionVersionBatchDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.DiagramQueryDTO;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.StartApprovalDTO;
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
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * 审批场景契约。
 *
 * <p>规则：只暴露审批语义；不暴露 nodeCode/skipType/handlerPath 等引擎概念；
 * Feign 调用的 requestId 由框架自动生成并通过 HTTP 请求头透传，provider 适配层读取，传输层重试天然复用同一个键；
 * 业务层重试须在 HTTP 请求头携带同一个 x-request-id，工作流在 24 小时内保存幂等记录并返回首次结果；
 * 当前仅 startApproval 启用幂等，其余写端点仍由调用方自行保证；
 * 租户由框架拦截器统一附加，业务调用方无感；批量读单批不超过 500，批量写单批不超过 100。</p>
 *
 * @author dqcer
 * @since 2026-11-27
 */
public interface WorkflowApprovalApiDef {

    /**
     * 场景：业务系统发起审批前按 flowCode 选择流程定义。
     * 规则：请求参数只有 code（flowCode），复用 defService.getByFlowCode；
     * 返回该 code 下所有版本定义，无结果返回空列表；
     * 不返回节点和连线，流程图走 batchGetDefinitionDiagrams。
     */
    @PostMapping(WorkflowConstant.BASE_PATH + "/definitions/batch-get")
    InnerResult<List<DefinitionVO>> batchGetDefinitions(
            @Valid @RequestBody DefinitionQueryDTO dto);

    /**
     * 场景：业务系统本地缓存流程定义后，批量校验定义版本是否变化。
     * 规则：definitionKeys 支持 flowCode 或 def_{definitionId}；单批不超过 500；
     * 返回 version、updateTime、publishStatus、activityStatus；未找到的定义返回 null。
     */
    @PostMapping(WorkflowConstant.BASE_PATH + "/definitions/versions")
    InnerResult<BatchQueryResult<String, DefinitionVersionVO>> batchGetDefinitionVersions(
            @Valid @RequestBody DefinitionVersionBatchDTO dto);

    /**
     * 场景：绑定流程前按 flowCode 预览流程图。
     * 规则：请求参数只有 code（flowCode），复用 defService.getByFlowCode；
     * 返回该 code 下所有版本定义图，不含实例进度；无结果返回空列表。
     */
    @PostMapping(WorkflowConstant.BASE_PATH + "/definitions/diagrams")
    InnerResult<List<DiagramVO>> batchGetDefinitionDiagrams(
            @Valid @RequestBody DiagramQueryDTO dto);

    /**
     * 场景：业务单据提交审批。
     * 规则：flowCode/businessId/operatorId 必填；businessId 在同一租户同一 flowCode 下只能对应一个运行中实例；
     * 幂等键由 Feign 框架自动生成并通过 HTTP 请求头透传，provider 适配层读取；业务层重试须在请求头携带同一个 x-request-id：
     * 24 小时内相同键与相同请求体（忽略 traceId）只发起一次流程，重试返回首次成功结果；
     * 同键不同请求体返回 999631，前一次仍在处理中返回 999633；
     * 业务属性放在 attributes，工作流不解释其含义；
     * 成功返回 instanceId/status/currentNode；失败返回 999634 等业务错误码。
     */
    @PostMapping(WorkflowConstant.BASE_PATH + "/approvals/start")
    InnerResult<StartProcessResult> startApproval(@Valid @RequestBody StartApprovalDTO dto);

    /**
     * 场景：业务单据列表页按 flowCode 批量展示审批状态。
     * 规则：请求参数为 code（flowCode）+ businessIds；按 flowCode+businessId 查询，租户由框架拦截器附加；
     * 返回 flowStatus/statusText/currentNode/currentApprover；无结果返回空列表；
     * 不查流程图、不查历史明细；单批不超过 500。
     */
    @PostMapping(WorkflowConstant.BASE_PATH + "/approvals/batch-status")
    InnerResult<List<ApprovalStatusVO>> batchGetApprovalStatus(
            @Valid @RequestBody ApprovalStatusQueryDTO dto);

    /**
     * 场景：业务单据列表页批量展示每个单据最近一次审批结果。列表页展示“最新审批结果”
     * 规则：keys 为 flowCode+businessId 列表，单批不超过 500；返回当前实例状态和最近一条审批记录；
     * 最近审批记录包含 handlerId、action、comment、updateTime 和 attributes；无实例或无历史返回 null。
     */
    @PostMapping(WorkflowConstant.BASE_PATH + "/approvals/batch-latest")
    InnerResult<BatchQueryResult<ProcessBusinessKey, LatestApprovalVO>> batchGetLatestApprovals(
            @Valid @RequestBody BusinessKeyBatchQueryDTO dto);

    /**
     * 场景：审批人同意任务。
     * 规则：taskId 必须是当前操作人的待办；
     * 幂等由调用方保证；成功后任务完成、实例推进到下一节点，最后节点完成时实例状态变为终态。
     */
    @PostMapping(WorkflowConstant.BASE_PATH + "/approvals/approve")
    InnerResult<TaskHandleResult> approve(@Valid @RequestBody ApprovalActionDTO dto);

    /**
     * 场景：审批人驳回任务。
     * 规则：taskId 必须是当前操作人的待办；幂等由调用方保证；
     * 驳回后任务完成、实例状态置为 REJECTED(9)；不产生下一节点任务。
     */
    @PostMapping(WorkflowConstant.BASE_PATH + "/approvals/reject")
    InnerResult<TaskHandleResult> reject(@Valid @RequestBody ApprovalActionDTO dto);

    /**
     * 场景：发起人撤回自己提交的审批。
     * 规则：operatorId 必须是实例 starterId；实例状态必须为 RUNNING(1)；
     * 终态实例不可撤回；幂等由调用方保证；
     * 撤回会完成全部运行中的任务、实例状态置为 WITHDRAWN(6)，并写入一条撤回历史。
     */
    @PostMapping(WorkflowConstant.BASE_PATH + "/approvals/cancel")
    InnerResult<ApprovalStatusVO> cancelApproval(@Valid @RequestBody CancelApprovalDTO dto);

    /**
     * 场景：业务单据详情页展示审批时间线。
     * 规则：按 flowCode+businessId 定位实例，租户由框架拦截器附加；实例不存在返回 999610；
     * 返回按 updateTime 倒序的历史记录，包含 node/handler/action/comment/time；
     * limit 为空默认 50，最大 200；无记录返回空列表。
     */
    @PostMapping(WorkflowConstant.BASE_PATH + "/approvals/history")
    InnerResult<List<HistoryVO>> getApprovalHistory(@Valid @RequestBody ApprovalHistoryQueryDTO dto);

    /**
     * 场景：绑定前看定义图；审批中看当前进度图。
     * 规则：businessId 为空时只返回定义图；businessId 不为空时定位实例并返回当前节点、
     * 当前办理人、已走节点和审批历史；实例不存在返回 999610；定义不存在返回 999600。
     */
    @PostMapping(WorkflowConstant.BASE_PATH + "/approvals/diagram")
    InnerResult<ApprovalDiagramVO> getApprovalDiagram(@Valid @RequestBody ApprovalDiagramQueryDTO dto);

    /**
     * 场景：业务系统渲染当前用户待办列表。
     * 规则：assigneeId 必填；游标分页，cursor 由服务返回；keyword/flowCode 可选；
     * 只返回当前用户可办理的任务；每页不超过 200。
     */
    @PostMapping(WorkflowConstant.BASE_PATH + "/tasks/todo-page")
    InnerResult<CursorPageVO<TaskVO>> pageTodoTasks(@Valid @RequestBody TodoCursorQueryDTO dto);
}
