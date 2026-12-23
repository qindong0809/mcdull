package io.gitee.dqcer.mcdull.ticket.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * SLA 监控视图（超时预警/已超时工单）。
 */
@Data
public class TicketSlaMonitorVO implements VO {

    private Integer ticketId;

    private String ticketNo;

    private String title;

    private String status;

    private String slaStatus;

    private LocalDateTime responseDeadline;

    private LocalDateTime resolveDeadline;

    private Long elapsedMinutes;
}
