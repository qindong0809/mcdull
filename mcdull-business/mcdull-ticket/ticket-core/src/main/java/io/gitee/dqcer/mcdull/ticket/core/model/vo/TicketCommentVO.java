package io.gitee.dqcer.mcdull.ticket.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评论视图（按可见范围过滤后返回）。
 */
@Data
public class TicketCommentVO implements VO {

    private Integer id;

    private Integer ticketId;

    private String scope;

    private String content;

    private Integer authorId;

    private LocalDateTime createdTime;
}
