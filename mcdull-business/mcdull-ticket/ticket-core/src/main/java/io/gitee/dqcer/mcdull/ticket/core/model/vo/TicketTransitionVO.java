package io.gitee.dqcer.mcdull.ticket.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工单状态变更时间线 VO。
 */
@Data
public class TicketTransitionVO implements VO {

    private Integer id;

    private String action;

    private String fromStatus;

    private String toStatus;

    private String operatorType;

    private String operatorId;

    private String reason;

    private LocalDateTime occurredAt;
}
