package io.gitee.dqcer.mcdull.ticket.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;


/**
 * 评论与内部备注（聚合根 TicketComment）。
 */
@Data
@TableName("tk_ticket_comment")
public class TicketCommentEntity extends BaseEntity<Integer> {


    private String tenantId;

    private Integer ticketId;

    private String scope;

    private String content;

    private Integer authorId;


}
