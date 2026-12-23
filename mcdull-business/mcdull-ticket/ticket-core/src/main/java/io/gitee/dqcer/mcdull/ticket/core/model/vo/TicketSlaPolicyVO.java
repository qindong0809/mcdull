package io.gitee.dqcer.mcdull.ticket.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

/**
 * SLA 策略视图。
 */
@Data
public class TicketSlaPolicyVO implements VO {

    private Integer id;

    private String code;

    private String name;

    private Integer version;

    private Long responseMinutes;

    private Long resolutionMinutes;

    private Integer serviceId;

    private Integer ticketTypeId;

    private Integer priority;

    private String calendarMode;
}
