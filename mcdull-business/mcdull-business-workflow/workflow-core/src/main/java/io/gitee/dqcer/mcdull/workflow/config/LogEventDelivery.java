package io.gitee.dqcer.mcdull.workflow.config;

import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.workflow.core.application.EventDeliveryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * 日志投递适配器：第一版默认实现。
 *
 * <p>把事件内容写入日志即视为送达，用于先跑通 outbox 的状态闭环。
 * 真实下游确认后，新增 Feign/MQ 适配器并用 {@code @Primary} 顶替本实现，
 * relay 编排逻辑无需改动。</p>
 *
 * @author dqcer
 */
@Primary
@Component
public class LogEventDelivery implements EventDeliveryPort {

    private static final Logger log = LoggerFactory.getLogger(LogEventDelivery.class);

    @Override
    public boolean deliver(String eventType, String aggregateId, String payloadJson) {
        LogHelp.info(log, "outbox deliver eventType={}, aggregateId={}, payload={}",
                eventType, aggregateId, payloadJson);
        return true;
    }
}
