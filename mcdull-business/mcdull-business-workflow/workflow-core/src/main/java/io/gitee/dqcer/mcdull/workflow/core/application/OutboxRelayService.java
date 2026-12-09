package io.gitee.dqcer.mcdull.workflow.core.application;

import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.framework.mysql.service.TenantTaskExecutor;
import io.gitee.dqcer.mcdull.system.api.service.TenantApi;
import io.gitee.dqcer.mcdull.system.api.vo.EnabledTenantVO;
import io.gitee.dqcer.mcdull.workflow.api.constants.WorkflowConstant;
import io.gitee.dqcer.mcdull.workflow.model.bo.OutboxEventBO;
import io.gitee.dqcer.mcdull.workflow.web.manager.OutboxManager;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * 发件箱 relay 编排：枚举开通 workflow 的租户 → 借平台执行器切库 → 领取 → 投递 → 结算。
 *
 * <p>投递在事务外执行（{@link EventDeliveryPort}），领取与结算分别由
 * {@link OutboxManager} 的独立事务承载；租户切库与异常隔离由
 * {@link TenantTaskExecutor} 统一提供，本类只保留 outbox 特有逻辑。</p>
 *
 * @author dqcer
 */
@Service
public class OutboxRelayService {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelayService.class);

    /** 单租户单次领取上限。 */
    private static final int BATCH_LIMIT = 100;

    /** 最大重试次数；到达后置 FAILED，不再自动投递。 */
    private static final int MAX_RETRIES = 8;

    /** 退避基数（秒）：2^n，带上限。 */
    private static final long BACKOFF_BASE_SECONDS = 5L;

    private static final long BACKOFF_MAX_SECONDS = 3600L;

    @Resource
    private TenantApi tenantApi;
    @Resource
    private TenantTaskExecutor tenantTaskExecutor;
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
        List<Integer> tenantIds = loadWorkflowTenantIds();
        if (tenantIds.isEmpty()) {
            return 0;
        }
        int[] delivered = {0};
        tenantTaskExecutor.execute(tenantIds, r -> delivered[0] += drainTenant());
        return delivered[0];
    }

    private List<Integer> loadWorkflowTenantIds() {
        InnerResult<List<EnabledTenantVO>> result;
        try {
            result = tenantApi.listEnabled();
        } catch (RuntimeException ex) {
            LogHelp.error(log, "load enabled tenants failed, skip this round. cause={}", ex.getMessage());
            return Collections.emptyList();
        }
        if (result == null || !result.isOk()) {
            LogHelp.error(log, "load enabled tenants rejected: {}", result == null ? "null" : result.getMessage());
            return Collections.emptyList();
        }
        List<EnabledTenantVO> data = result.unwrapOrNull();
        if (data == null) {
            return Collections.emptyList();
        }
        return data.stream()
                .filter(tenant -> tenant.getApplicationCode() != null
                        && tenant.getApplicationCode().contains(WorkflowConstant.APPLICATION_CODE))
                .map(EnabledTenantVO::getTenantId)
                .toList();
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
                boolean ok = eventDeliveryPort.deliver(event.getEventType(), event.getAggregateId(), event.getPayloadJson());
                if (ok) {
                    outboxManager.markSent(event.getId());
                    delivered++;
                } else {
                    scheduleRetry(event, now);
                }
            } catch (RuntimeException ex) {
                LogHelp.error(log, "outbox deliver failed. eventId={}, eventType={}, cause={}", event.getId(), event.getEventType(), ex.getMessage());
                scheduleRetry(event, now);
            }
        }
        return delivered;
    }

    private void scheduleRetry(OutboxEventBO event, Date now) {
        int retryCount = event.getRetryCount() + 1;
        boolean terminal = retryCount >= MAX_RETRIES;
        long delay = Math.min(BACKOFF_BASE_SECONDS << Math.min(retryCount, 10), BACKOFF_MAX_SECONDS);
        Date nextRetryTime = Date.from(Instant.ofEpochMilli(now.getTime() + delay * 1000L));
        outboxManager.markRetry(event.getId(), retryCount, nextRetryTime, terminal);
    }
}
