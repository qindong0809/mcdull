package io.gitee.dqcer.mcdull.ticket.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 评论/内部备注入参（scope 由服务端结合角色校验，不信任客户端声明 INTERNAL）。
 */
@Data
public class TicketCommentDTO implements DTO {

    @NotNull(message = "ticket.id.required")
    private Integer ticketId;

    @NotBlank(message = "ticket.comment.content.required")
    private String content;

    /** PUBLIC / INTERNAL；申请人与普通处理人员仅可 PUBLIC */
    private String scope;
}
