package io.gitee.dqcer.mcdull.ticket.core.web.controller;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.web.basic.BasicController;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketAttachmentDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketCommentDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketAttachmentVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketCommentVO;
import io.gitee.dqcer.mcdull.ticket.core.web.service.ITicketCollaborationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 评论与附件关联接口（Ticket V2.2 第 14.1 节）。
 */
@Tag(name = "Ticket collaboration")
@RestController
@RequestMapping("/ticket")
public class TicketCollaborationController extends BasicController {

    @Resource
    private ITicketCollaborationService collaborationService;

    @Operation(summary = "添加评论/内部备注")
    @PostMapping("/tickets/{id}/comments")
    @SaCheckEL("stp.checkPermission('ticket:comment') or stp.checkPermission('ticket:handle')")
    public Result<Integer> addComment(@PathVariable("id") Integer id, @RequestBody @Valid TicketCommentDTO dto) {
        dto.setTicketId(id);
        return Result.success(collaborationService.addComment(dto));
    }

    @Operation(summary = "评论列表（按可见范围过滤）")
    @GetMapping("/tickets/{id}/comments")
    @SaCheckEL("stp.checkPermission('ticket:read')")
    public Result<List<TicketCommentVO>> listComments(@PathVariable("id") Integer id) {
        return Result.success(collaborationService.listComments(id));
    }

    @Operation(summary = "关联附件")
    @PostMapping("/tickets/{id}/attachments")
    @SaCheckEL("stp.checkPermission('ticket:comment') or stp.checkPermission('ticket:handle')")
    public Result<Integer> addAttachment(@PathVariable("id") Integer id, @RequestBody @Valid TicketAttachmentDTO dto) {
        dto.setTicketId(id);
        return Result.success(collaborationService.addAttachment(dto));
    }

    @Operation(summary = "附件列表（按可见范围过滤）")
    @GetMapping("/tickets/{id}/attachments")
    @SaCheckEL("stp.checkPermission('ticket:read')")
    public Result<List<TicketAttachmentVO>> listAttachments(@PathVariable("id") Integer id) {
        return Result.success(collaborationService.listAttachments(id));
    }
}
