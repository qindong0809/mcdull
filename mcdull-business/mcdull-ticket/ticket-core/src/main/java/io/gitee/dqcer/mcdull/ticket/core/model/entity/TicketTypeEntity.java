package io.gitee.dqcer.mcdull.ticket.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;


/**
 * 工单类型（聚合根 TicketType）。
 */
@Data
@TableName("tk_ticket_type")
public class TicketTypeEntity extends BaseEntity<Integer> {


    private String tenantId;

    private String code;

    private String name;

    private Integer approvalRequired;

    private Integer defaultFormVersionId;

    private Integer defaultGroupId;

    private Integer defaultSlaPolicyId;

    private Integer sort;






}
