package io.gitee.dqcer.mcdull.ticket.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;


/**
 * 表单版本（定义聚合内的不可变版本，已发布版本禁止修改）。
 */
@Data
@TableName("tk_ticket_form_version")
public class TicketFormVersionEntity extends BaseEntity<Integer> {


    private String tenantId;

    private Integer definitionId;

    private Integer version;

    private String jsonSchema;

    private String status;






}
