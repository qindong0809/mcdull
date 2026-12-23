package io.gitee.dqcer.mcdull.ticket.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * SLA 运行记录（Ticket 内部实体，自然时间计算）。
 */
@Data
@TableName("tk_ticket_sla_record")
public class TicketSlaRecordEntity extends BaseEntity<Integer> {


    private String tenantId;

    private Integer ticketId;

    private Integer slaPolicyVersionId;

    private String slaStatus;

    private LocalDateTime responseDeadline;

    private LocalDateTime resolveDeadline;

    private LocalDateTime firstResponseAt;

    private String pauseIntervals;

    private Long elapsedMinutes;

    private String calcBasis;


}
