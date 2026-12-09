package io.gitee.dqcer.mcdull.workflow.web.mapper;

import io.gitee.dqcer.mcdull.workflow.model.bo.OutboxEventBO;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 事件发件箱 Mapper：只读写 flow_event_outbox。
 *
 * @author dqcer
 */
public interface OutboxMapper {

    /**
     * 查询一批待投递事件（FOR UPDATE SKIP LOCKED，须在事务内调用）。
     */
    List<OutboxEventBO> lockPending(@Param("now") Date now,
                                    @Param("limit") int limit);

    /**
     * 将已锁定的事件置 PROCESSING并绑定租约（与 lockPending 同事务）。
     */
    int markProcessing(@Param("ids") List<Long> ids,
                       @Param("now") Date now,
                       @Param("leaseSeconds") int leaseSeconds);

    /**
     * 标记投递成功。
     */
    int markSent(@Param("id") Long id);

    /**
     * 标记失败：按次数退避重试，或到达上限后终态 FAILED。
     */
    int markRetry(@Param("id") Long id,
                  @Param("retryCount") int retryCount,
                  @Param("nextRetryTime") Date nextRetryTime,
                  @Param("terminal") boolean terminal);

    /**
     * 回收超时未结算的 PROCESSING 记录（实例崩溃残留）。
     */
    int recycleExpired(@Param("now") Date now,
                       @Param("leaseSeconds") int leaseSeconds);
}
