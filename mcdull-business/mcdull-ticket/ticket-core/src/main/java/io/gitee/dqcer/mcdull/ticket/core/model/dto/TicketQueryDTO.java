package io.gitee.dqcer.mcdull.ticket.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.dto.PagedDTO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 工单分页查询入参（筛选字段白名单，租户由可信上下文注入）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TicketQueryDTO extends PagedDTO {

    private String status;

    private Integer priority;

    private Integer serviceId;

    private Integer requesterId;

    private Integer assigneeId;

    private Integer assigneeGroupId;
}
