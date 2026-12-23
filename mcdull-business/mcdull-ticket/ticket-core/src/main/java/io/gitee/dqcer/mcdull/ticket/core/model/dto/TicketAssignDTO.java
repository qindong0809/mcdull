package io.gitee.dqcer.mcdull.ticket.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import lombok.Data;

/**
 * 工单分派 / 转派入参。
 */
@Data
public class TicketAssignDTO implements DTO {

    private Integer assigneeGroupId;

    private Integer assigneeId;

    private String reason;

    private Integer version;
}
