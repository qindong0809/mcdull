package io.gitee.dqcer.mcdull.ticket.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 附件关联视图（按可见范围过滤后返回）。
 */
@Data
public class TicketAttachmentVO implements VO {

    private Integer id;

    private Integer ticketId;

    private String fileId;

    private String purpose;

    private String visibility;

    private Integer uploaderId;

    private LocalDateTime createdTime;
}
