package io.gitee.dqcer.mcdull.ticket.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;


/**
 * SLA 策略与版本（聚合根 TicketSlaPolicy）。
 */
@Data
@TableName("tk_ticket_sla_policy")
public class TicketSlaPolicyEntity extends BaseEntity<Integer> {


    private String tenantId;

    private String code;

    private String name;

    private Integer version;

    private Integer serviceId;

    private Integer ticketTypeId;

    private Integer priority;

    private Long responseMinutes;

    private Long resolutionMinutes;

    private Integer calendarId;

    private String calendarMode;






}
