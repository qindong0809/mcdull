package io.gitee.dqcer.mcdull.ticket.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;

/**
 * 工单编号序列（并发发号）。
 */
@Data
@TableName("tk_ticket_seq")
public class TicketSeqEntity extends BaseEntity<Integer> {


    private String tenantId;

    private String seqDate;

    private Long currentValue;
}
