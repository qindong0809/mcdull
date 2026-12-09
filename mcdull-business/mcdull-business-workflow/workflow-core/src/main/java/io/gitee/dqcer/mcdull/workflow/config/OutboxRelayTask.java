package io.gitee.dqcer.mcdull.workflow.config;

import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.scheduler.node.BackoffStrategy;
import io.gitee.dqcer.mcdull.framework.scheduler.node.McdullScheduleDefinition;
import io.gitee.dqcer.mcdull.framework.scheduler.node.McdullScheduledTask;
import io.gitee.dqcer.mcdull.framework.scheduler.node.TaskContext;
import io.gitee.dqcer.mcdull.workflow.core.application.OutboxRelayService;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * outbox relay 定时任务：每 10 秒扫描一轮。
 *
 * <p>集群执行由 db-scheduler 行锁保证；本类只做调度壳，
 * 业务逻辑全部在 {@link OutboxRelayService}。</p>
 *
 * @author dqcer
 */
@Component
public class OutboxRelayTask implements McdullScheduledTask<Void> {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelayTask.class);

    public static final String TASK_NAME = "workflow-outbox-relay";

    @Resource
    private OutboxRelayService outboxRelayService;

    @Override
    public McdullScheduleDefinition definition() {
        return McdullScheduleDefinition.builder()
                .name(TASK_NAME)
                .fixedDelayMs(10_000L)
                .maxRetries(0)
                .backoff(BackoffStrategy.NONE)
                .build();
    }

    @Override
    public void execute(TaskContext<Void> context) {
        LogHelp.info(log, "outbox relay starting");
        int delivered = outboxRelayService.runOnce();
        if (delivered > 0) {
            LogHelp.info(log, "outbox relay delivered {} event(s)", delivered);
        }
    }
}
