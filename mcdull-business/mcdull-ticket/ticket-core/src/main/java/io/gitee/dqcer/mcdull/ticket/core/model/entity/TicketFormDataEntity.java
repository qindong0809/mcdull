package io.gitee.dqcer.mcdull.ticket.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;


/**
 * 工单动态表单数据（冻结 Schema + 有类型定义的扩展值）。
 */
@Data
@TableName("tk_ticket_form_data")
public class TicketFormDataEntity extends BaseEntity<Integer> {


    private String tenantId;

    private Integer ticketId;

    private Integer formVersionId;

    private String schemaSnapshot;

    private String typedDataJson;

}
