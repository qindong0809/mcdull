package io.gitee.dqcer.mcdull.workflow.web.manager;

import io.gitee.dqcer.mcdull.framework.base.storage.TenantContext;
import io.gitee.dqcer.mcdull.workflow.model.bo.OutboxEventBO;
import io.gitee.dqcer.mcdull.workflow.model.enums.OutboxStatusEnum;
import io.gitee.dqcer.mcdull.workflow.web.mapper.OutboxMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * 发件箱事务边界：每个方法一个独立短事务，投递动作不进入事务。
 *
 * <p>放在 Manager 层而非 Service，是为了让 {@code REQUIRES_NEW} 不被 relay 编排方法的事务包裹；
 * 领取与结算分属两个事务，避免外部 IO 持有数据库连接。</p>
 *
 * <p>领取时生成的租约到期时间同时写入数据库并回填事件 BO，结算 SQL 以它作为凭证校验，
 * 使租约过期后被其他实例重新领取的事件，不会被旧实例的迟到结算覆盖。</p>
 *
 * @author dqcer
 */
@Component
public class OutboxManager {

    /** 领取后租约时长（秒）；超时未结算视为实例崩溃，由回收任务重置。 */
    static final int LEASE_SECONDS = 120;

    @Resource
    private OutboxMapper outboxMapper;

    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public List<OutboxEventBO> claim(Date now, int limit) {
        String tenantId = TenantContext.currentTenantId();
        List<OutboxEventBO> locked = outboxMapper.lockPending(tenantId, now, limit, OutboxStatusEnum.claimableCodes());
        if (locked == null || locked.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> ids = locked.stream().map(OutboxEventBO::getId).toList();
        Date leaseExpire = Date.from(now.toInstant().plusSeconds(LEASE_SECONDS));
        outboxMapper.markProcessing(tenantId, ids, leaseExpire, now,
                OutboxStatusEnum.processingCode(), OutboxStatusEnum.claimableCodes());
        // 回填租约凭证：SQL 写入的 locked_at 必须与传递给结算方法的值一致，
        // 否则 CAS 条件永远无法命中，事件会卡在 PROCESSING 直到租约回收。
        locked.forEach(event -> event.setLockedAt(leaseExpire));
        return new ArrayList<>(locked);
    }

    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void markSent(Long id, Date expectedLockedAt) {
        outboxMapper.markSent(TenantContext.currentTenantId(), id, OutboxStatusEnum.sentCode(),
                OutboxStatusEnum.processingCode(), expectedLockedAt);
    }

    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void markRetry(Long id, int retryCount, Date nextRetryTime, boolean terminal, Date expectedLockedAt) {
        String tenantId = TenantContext.currentTenantId();
        String targetStatus = terminal
                ? OutboxStatusEnum.terminalFailureCode()
                : OutboxStatusEnum.retryWaitingCode();
        outboxMapper.markRetry(tenantId, id, retryCount, nextRetryTime, targetStatus,
                OutboxStatusEnum.processingCode(), expectedLockedAt);
    }

    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public int recycleExpired(Date now) {
        return outboxMapper.recycleExpired(TenantContext.currentTenantId(), now,
                OutboxStatusEnum.retryWaitingCode(), OutboxStatusEnum.processingCode());
    }
}
