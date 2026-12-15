package io.gitee.dqcer.mcdull.workflow.api.service.def;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.workflow.api.constants.WorkflowConstant;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.WorkflowEventDTO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 工作流事件回调契约：由各业务服务实现，workflow 主动投递。
 *
 * <p>与 {@code WorkflowApprovalApiDef} 方向相反：本接口的调用方是 workflow（走 RestTemplate +
 * LoadBalancer），实现方是业务服务（Spring MVC Controller）。接口只定义服务端契约，
 * 不标注 {@code @RpcClient}，避免被误当作 Feign 客户端代理。</p>
 *
 * @author dqcer
 */
public interface WorkflowCallbackApiDef {

    /**
     * 场景：workflow 把流程事件（启动/任务/完成/撤回等）投递到业务系统。
     *
     * <p>规则：按 flowCode 前缀路由到 {appCode}-bootstrap；返回 true 表示送达，
     * false 或异常触发 relay 退避重试（最多 8 次后置 DEAD 死信终态，不再自动投递，需人工介入）；
     * 业务必须按 aggregateId + eventType 幂等，因为投递语义是 at-least-once。</p>
     */
    @PostMapping(WorkflowConstant.CALLBACK_PATH)
    InnerResult<Boolean> onWorkflowEvent(@Valid @RequestBody WorkflowEventDTO dto);
}
