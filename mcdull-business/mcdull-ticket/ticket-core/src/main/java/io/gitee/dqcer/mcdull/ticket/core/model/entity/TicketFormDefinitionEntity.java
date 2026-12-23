package io.gitee.dqcer.mcdull.ticket.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;


/**
 * 表单定义（聚合根 TicketFormDefinition）。
 */
@Data
@TableName("tk_ticket_form_definition")
public class TicketFormDefinitionEntity extends BaseEntity<Integer> {


    private String tenantId;

    private String code;

    private String name;

    private Integer currentVersion;






}
