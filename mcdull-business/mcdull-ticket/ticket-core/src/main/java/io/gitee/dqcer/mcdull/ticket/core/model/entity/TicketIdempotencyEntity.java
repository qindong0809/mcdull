package io.gitee.dqcer.mcdull.ticket.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;


/**
 * 命令与审批回调幂等表（唯一键 tenant_id + idempotency_key + command_type）。
 */
@Data
@TableName("tk_ticket_idempotency")
public class TicketIdempotencyEntity extends BaseEntity<Integer> {


    private String tenantId;

    private String idempotencyKey;

    private String commandType;

    private String resultJson;

}
