package io.gitee.dqcer.mcdull.workflow.core.application;

import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantContext;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantTaskExecutorPort;
import io.gitee.dqcer.mcdull.workflow.api.constants.WorkflowConstant;
import io.gitee.dqcer.mcdull.workflow.model.bo.OutboxEventBO;
import io.gitee.dqcer.mcdull.workflow.web.manager.OutboxManager;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 发件箱 relay 编排：借平台执行器切库后，领取 → 投递 → 结算。
 *
 * <p>租户发现、appCode 过滤、切库与异常隔离均由 {@link TenantTaskExecutorPort} 提供，
 * 本类只保留 outbox 特有逻辑。投递在事务外执行（{@link EventDeliveryPort}），
 * 领取与结算由 {@link OutboxManager} 的独立事务承载。</p>
 *
 * @author dqcer
 */
@Service
public class OutboxRelayService {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelayService.class);

    /** 单租户单次领取上限。 */
    private static final int BATCH_LIMIT = 100;

    /** 最大重试次数；达到后置死信终态 DEAD，不再自动投递、不再排期。 */
    private static final int MAX_RETRIES = 8;

    /** 退避基数（秒）：2^n，带上限。 */
    private static final long BACKOFF_BASE_SECONDS = 5L;

    private static final long BACKOFF_MAX_SECONDS = 3600L;

    @Resource
    private TenantTaskExecutorPort tenantTaskExecutor;
    @Resource
    private OutboxManager outboxManager;
    @Resource
    private EventDeliveryPort eventDeliveryPort;

    /**
     * 执行一轮扫描。
     *
     * @return 本轮成功投递的事件数
     */
    public int runOnce() {
        AtomicInteger delivered = new AtomicInteger();
        tenantTaskExecutor.execute(WorkflowConstant.APPLICATION_CODE,
                tenantId -> delivered.addAndGet(drainTenant()));
        return delivered.get();
    }

    private int drainTenant() {
        Date now = new Date();
        outboxManager.recycleExpired(now);
        List<OutboxEventBO> events = outboxManager.claim(now, BATCH_LIMIT);
        if (events.isEmpty()) {
            return 0;
        }

        int delivered = 0;
        for (OutboxEventBO event : events) {
            try {
                boolean ok = eventDeliveryPort.deliver(TenantContext.currentTenantId(), event.getEventType(),
                        event.getFlowCode(), event.getAggregateId(), event.getPayloadJson());
                if (ok) {
                    outboxManager.markSent(event.getId(), event.getLockedAt());
                    delivered++;
                } else {
                    scheduleRetry(event, now);
                }
            } catch (RuntimeException ex) {
                LogHelp.error(log, "outbox deliver failed. eventId={}, eventType={}, cause={}",
                        event.getId(), event.getEventType(), ex.getMessage());
                scheduleRetry(event, now);
            }
        }
        return delivered;
    }

    private void scheduleRetry(OutboxEventBO event, Date now) {
        int retryCount = event.getRetryCount() + 1;
        boolean terminal = retryCount >= MAX_RETRIES;
        Date nextRetryTime = null;
        if (terminal) {
            // 死信终态不写下次重试时间：领取条件要求 next_retry_time <= now，
            // NULL 使该行永久失去被领取的可能，杜绝无限重试。
            LogHelp.error(log, "outbox event moved to dead letter. eventId={}, eventType={}, flowCode={}, "
                            + "aggregateId={}, retryCount={}, manual intervention required",
                    event.getId(), event.getEventType(), event.getFlowCode(), event.getAggregateId(), retryCount);
        } else {
            long delay = Math.min(BACKOFF_BASE_SECONDS << Math.min(retryCount, 10), BACKOFF_MAX_SECONDS);
            nextRetryTime = Date.from(Instant.ofEpochMilli(now.getTime() + delay * 1000L));
        }
        outboxManager.markRetry(event.getId(), retryCount, nextRetryTime, terminal, event.getLockedAt());
    }
}
