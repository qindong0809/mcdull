package io.gitee.dqcer.mcdull.ticket.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工单状态变更记录（面向业务处理过程的时间线）。
 */
@Data
@TableName("tk_ticket_status_transition")
public class TicketStatusTransitionEntity extends BaseEntity<Integer> {


    private String tenantId;

    private Integer ticketId;

    private String action;

    private String fromStatus;

    private String toStatus;

    private String operatorType;

    private String operatorId;

    private String reason;

    private LocalDateTime occurredAt;
}
