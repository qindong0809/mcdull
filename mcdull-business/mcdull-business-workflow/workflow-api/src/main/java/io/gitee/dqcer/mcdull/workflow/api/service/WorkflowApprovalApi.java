package io.gitee.dqcer.mcdull.workflow.api.service;

import io.gitee.dqcer.mcdull.framework.feign.rpc.RpcClient;
import io.gitee.dqcer.mcdull.workflow.api.constants.WorkflowConstant;
import io.gitee.dqcer.mcdull.workflow.api.service.def.WorkflowApprovalApiDef;

/**
 * 审批场景对外 RPC 入口。
 *
 * @author dqcer
 * @since 2026-11-27
 */
@RpcClient(value = WorkflowConstant.SERVICE_NAME, contextId = "WorkflowApprovalApi")
public interface WorkflowApprovalApi extends WorkflowApprovalApiDef {
}
