package io.gitee.dqcer.mcdull.workflow.web.mapper;

import io.gitee.dqcer.mcdull.workflow.model.bo.OutboxEventBO;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 事件发件箱 Mapper：只读写 flow_event_outbox。
 *
 * <p>所有状态值由调用方从 {@code OutboxStatusEnum} 派生后以参数传入，
 * 本接口与 XML 均不出现状态字面量，避免状态语义在多处 SQL 间漂移。</p>
 *
 * @author dqcer
 */
public interface OutboxMapper {

    /**
     * 查询一批可领取事件（FOR UPDATE SKIP LOCKED，须在事务内调用）。
     */
    List<OutboxEventBO> lockPending(@Param("tenantId") String tenantId,
                                    @Param("now") Date now,
                                    @Param("limit") int limit,
                                    @Param("claimableStatuses") List<String> claimableStatuses);

    /**
     * 将已锁定的事件置 PROCESSING 并绑定租约（与 lockPending 同事务）。
     *
     * @param leaseExpire 租约到期时间，由 Java 侧一次计算后同时写入数据库并回填事件 BO
     */
    int markProcessing(@Param("tenantId") String tenantId,
                       @Param("ids") List<Long> ids,
                       @Param("leaseExpire") Date leaseExpire,
                       @Param("now") Date now,
                       @Param("processingStatus") String processingStatus,
                       @Param("claimableStatuses") List<String> claimableStatuses);

    /**
     * 标记投递成功：仅当事件仍处于 PROCESSING 且租约凭证匹配时生效。
     */
    int markSent(@Param("tenantId") String tenantId,
                 @Param("id") Long id,
                 @Param("sentStatus") String sentStatus,
                 @Param("processingStatus") String processingStatus,
                 @Param("expectedLockedAt") Date expectedLockedAt);

    /**
     * 标记失败：按次数退避重试，达到上限后置死信终态。
     * 仅当事件仍处于 PROCESSING 且租约凭证匹配时生效。
     */
    int markRetry(@Param("tenantId") String tenantId,
                  @Param("id") Long id,
                  @Param("retryCount") int retryCount,
                  @Param("nextRetryTime") Date nextRetryTime,
                  @Param("targetStatus") String targetStatus,
                  @Param("processingStatus") String processingStatus,
                  @Param("expectedLockedAt") Date expectedLockedAt);

    /**
     * 回收超时未结算的 PROCESSING 记录（实例崩溃残留）。
     */
    int recycleExpired(@Param("tenantId") String tenantId,
                       @Param("now") Date now,
                       @Param("pendingStatus") String pendingStatus,
                       @Param("processingStatus") String processingStatus);
}
