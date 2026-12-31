package io.gitee.dqcer.mcdull.workflow.core.application;

/**
 * 事件投递端口：outbox relay 通过本接口把事件送向下游。
 *
 * <p>端口定义在 Application 层，实现由外部适配器提供（当前为日志投递）。
 * 这样 relay 主流程不依赖具体传输方式，替换下游时无需改动领取/结算逻辑。</p>
 *
 * @author dqcer
 */
public interface EventDeliveryPort {

    /**
     * 投递单条事件。
     *
     * @param tenantId   归属租户 ID，由 relay 的 TenantContext 提供，供下游可信内部回调建立租户上下文
     * @param eventType  事件类型
     * @param flowCode   流程编码，回调路由键
     * @param aggregateId 聚合根标识
     * @param payloadJson 事件载荷
     * @return true 表示送达；false 表示下游拒绝，由调用方按退避重试
     */
    boolean deliver(String tenantId, String eventType, String flowCode, String aggregateId, String payloadJson);
}
