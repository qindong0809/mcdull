package io.gitee.dqcer.mcdull.workflow.web.manager;

import io.gitee.dqcer.mcdull.workflow.model.bo.OutboxEventBO;
import io.gitee.dqcer.mcdull.workflow.web.mapper.OutboxMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;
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
 * @author dqcer
 */
@Component
public class OutboxManager {

    /** 领取后租约时长（秒）；超时未结算视为实例崩溃，由回收任务重置。 */
    static final int LEASE_SECONDS = 120;

    @Resource
    private OutboxMapper outboxMapper;

    @Transactional(rollbackFor = Exception.class, propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public List<OutboxEventBO> claim(Date now, int limit) {
        List<OutboxEventBO> locked = outboxMapper.lockPending(now, limit);
        if (locked == null || locked.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> ids = locked.stream().map(OutboxEventBO::getId).toList();
        outboxMapper.markProcessing(ids, now, LEASE_SECONDS);
        return new ArrayList<>(locked);
    }

    @Transactional(rollbackFor = Exception.class, propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void markSent(Long id) {
        outboxMapper.markSent(id);
    }

    @Transactional(rollbackFor = Exception.class, propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void markRetry(Long id, int retryCount, Date nextRetryTime, boolean terminal) {
        outboxMapper.markRetry(id, retryCount, nextRetryTime, terminal);
    }

    @Transactional(rollbackFor = Exception.class, propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public int recycleExpired(Date now) {
        return outboxMapper.recycleExpired(now, LEASE_SECONDS);
    }
}
