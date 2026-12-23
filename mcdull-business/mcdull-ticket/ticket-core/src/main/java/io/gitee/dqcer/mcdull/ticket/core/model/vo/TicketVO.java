package io.gitee.dqcer.mcdull.ticket.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工单视图对象（Controller 出参，不直接暴露 Entity）。
 */
@Data
public class TicketVO implements VO {

    private Integer id;

    private String ticketNo;

    private Integer serviceId;

    private Integer ticketTypeId;

    private String title;

    private String description;

    private Integer priority;

    private Integer requesterId;

    private String status;

    private String approvalStatus;

    private Integer assigneeGroupId;

    private Integer assigneeId;

    private Integer formVersionId;

    private LocalDateTime submittedAt;

    private LocalDateTime acceptedAt;

    private LocalDateTime resolvedAt;

    private LocalDateTime closedAt;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
