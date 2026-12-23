package io.gitee.dqcer.mcdull.ticket.core.web.service;

import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketAttachmentDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketCommentDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketAttachmentVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketCommentVO;

import java.util.List;

/**
 * 评论与附件关联服务（可见范围由业务不变式强制校验）。
 */
public interface ITicketCollaborationService {

    Integer addComment(TicketCommentDTO dto);

    List<TicketCommentVO> listComments(Integer ticketId);

    Integer addAttachment(TicketAttachmentDTO dto);

    List<TicketAttachmentVO> listAttachments(Integer ticketId);
}
