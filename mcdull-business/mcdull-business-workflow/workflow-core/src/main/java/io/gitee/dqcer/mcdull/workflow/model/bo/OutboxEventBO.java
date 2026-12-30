package io.gitee.dqcer.mcdull.workflow.model.bo;

import io.gitee.dqcer.mcdull.framework.base.support.BO;
import lombok.Data;

import java.util.Date;

/**
 * 发件箱事件快照：relay 领取后在各阶段间传递。
 *
 * @author dqcer
 */
@Data
public class OutboxEventBO implements BO {

    private Long id;

    private String tenantId;

    private String eventType;

    private String flowCode;

    private String aggregateId;

    private String payloadJson;

    private int retryCount;

    private Date nextRetryTime;

    /**
     * 领取时绑定的租约到期时间，由 Manager 在 markProcessing 后回填。
     * 结算 SQL 以此作为凭证校验，防止租约过期后被其他实例重新领取时，
     * 旧实例的迟到结算覆盖新实例的事件状态。
     */
    private Date lockedAt;
}
