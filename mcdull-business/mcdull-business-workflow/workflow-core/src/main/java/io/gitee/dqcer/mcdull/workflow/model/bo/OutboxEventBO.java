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

    private String eventType;

    private String flowCode;

    private String aggregateId;

    private String payloadJson;

    private int retryCount;

    private Date nextRetryTime;
}
