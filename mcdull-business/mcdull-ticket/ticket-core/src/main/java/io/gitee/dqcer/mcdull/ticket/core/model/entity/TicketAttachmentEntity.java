package io.gitee.dqcer.mcdull.ticket.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;


/**
 * 附件关联（复用 system 文件服务，不存二进制，聚合根 TicketAttachment）。
 */
@Data
@TableName("tk_ticket_attachment")
public class TicketAttachmentEntity extends BaseEntity<Integer> {


    private String tenantId;

    private Integer ticketId;

    private String fileId;

    private String purpose;

    private String visibility;

    private Integer uploaderId;


}
