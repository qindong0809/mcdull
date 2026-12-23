package io.gitee.dqcer.mcdull.ticket.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工单主表（聚合根 Ticket）。
 */
@Data
@TableName("tk_ticket")
public class TicketEntity extends BaseEntity<Integer> {


    private String ticketNo;

    private String tenantId;

    private Integer serviceId;

    private Integer ticketTypeId;

    private String title;

    private String description;

    private Integer priority;

    private Integer requesterId;

    private Integer requesterOrgId;

    private String status;

    private String approvalStatus;

    private Integer assigneeGroupId;

    private Integer assigneeId;

    private Integer formVersionId;

    private Integer slaPolicyVersionId;

    private Integer slaRecordId;

    private LocalDateTime submittedAt;

    private LocalDateTime acceptedAt;

    private LocalDateTime resolvedAt;

    private LocalDateTime closedAt;

    private String externalBizType;

    private String externalBizId;

    private String tags;

    private Integer version;






}
