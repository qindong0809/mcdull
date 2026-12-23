package io.gitee.dqcer.mcdull.ticket.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;


/**
 * 审批实例关联（Warm Flow instanceId → TicketId，回调路由与幂等依据）。
 */
@Data
@TableName("tk_ticket_approval_ref")
public class TicketApprovalRefEntity extends BaseEntity<Integer> {


    private String tenantId;

    private Integer ticketId;

    private String flowInstanceId;

    private String approvalStatus;


}
