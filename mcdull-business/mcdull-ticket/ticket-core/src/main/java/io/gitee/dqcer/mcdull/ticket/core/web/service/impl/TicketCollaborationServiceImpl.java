package io.gitee.dqcer.mcdull.ticket.core.web.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.ticket.api.enums.CommentScopeEnum;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketAttachmentDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketCommentDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketAttachmentEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketCommentEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketAttachmentVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketCommentVO;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketAttachmentMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketCommentMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.service.ITicketCollaborationService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 评论与附件关联实现。
 *
 * <p>业务不变式（V2.2 第 11/12 节）：申请人只能查看 PUBLIC 评论与 PUBLIC 附件；
 * 内部备注/内部附件必须对申请人不可见，查询按角色过滤而非仅靠前端隐藏。</p>
 */
@Service
public class TicketCollaborationServiceImpl implements ITicketCollaborationService {

    @Resource
    private TicketCommentMapper commentMapper;

    @Resource
    private TicketAttachmentMapper attachmentMapper;

    @Resource
    private TicketMapper ticketMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer addComment(TicketCommentDTO dto) {
        TicketEntity ticket = requireTicket(dto.getTicketId());
        String requestedScope = dto.getScope() == null ? CommentScopeEnum.PUBLIC.getCode() : dto.getScope();
        String scope;
        if (CommentScopeEnum.INTERNAL.getCode().equals(requestedScope)) {
            if (!canSeeInternal(ticket)) {
                throw new BusinessException("ticket.comment.internal.forbidden");
            }
            scope = CommentScopeEnum.INTERNAL.getCode();
        } else if (CommentScopeEnum.SYSTEM.getCode().equals(requestedScope)) {
            throw new BusinessException("ticket.comment.system.immutable");
        } else {
            scope = CommentScopeEnum.PUBLIC.getCode();
        }
        TicketCommentEntity entity = new TicketCommentEntity();
        entity.setTenantId(ticket.getTenantId());
        entity.setTicketId(ticket.getId());
        entity.setScope(scope);
        entity.setContent(dto.getContent());
        entity.setAuthorId(UserContextHolder.userId());
        commentMapper.insert(entity);
        return entity.getId();
    }

    @Override
    public List<TicketCommentVO> listComments(Integer ticketId) {
        TicketEntity ticket = requireTicket(ticketId);
        boolean internal = canSeeInternal(ticket);
        return commentMapper.selectList(Wrappers.<TicketCommentEntity>lambdaQuery()
                        .eq(TicketCommentEntity::getTenantId, ticket.getTenantId())
                        .eq(TicketCommentEntity::getTicketId, ticketId)
                        .ne(!internal, TicketCommentEntity::getScope, CommentScopeEnum.INTERNAL.getCode())
                        .orderByAsc(TicketCommentEntity::getCreatedTime))
                .stream().map(e -> BeanUtil.toBean(e, TicketCommentVO.class)).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer addAttachment(TicketAttachmentDTO dto) {
        TicketEntity ticket = requireTicket(dto.getTicketId());
        String visibility = "INTERNAL".equals(dto.getVisibility()) && canSeeInternal(ticket)
                ? "INTERNAL" : "PUBLIC";
        TicketAttachmentEntity entity = new TicketAttachmentEntity();
        entity.setTenantId(ticket.getTenantId());
        entity.setTicketId(ticket.getId());
        entity.setFileId(dto.getFileId());
        entity.setPurpose(dto.getPurpose());
        entity.setVisibility(visibility);
        entity.setUploaderId(UserContextHolder.userId());
        attachmentMapper.insert(entity);
        return entity.getId();
    }

    @Override
    public List<TicketAttachmentVO> listAttachments(Integer ticketId) {
        TicketEntity ticket = requireTicket(ticketId);
        boolean internal = canSeeInternal(ticket);
        return attachmentMapper.selectList(Wrappers.<TicketAttachmentEntity>lambdaQuery()
                        .eq(TicketAttachmentEntity::getTenantId, ticket.getTenantId())
                        .eq(TicketAttachmentEntity::getTicketId, ticketId)
                        .ne(!internal, TicketAttachmentEntity::getVisibility, "INTERNAL")
                        .orderByAsc(TicketAttachmentEntity::getCreatedTime))
                .stream().map(e -> BeanUtil.toBean(e, TicketAttachmentVO.class)).collect(Collectors.toList());
    }

    /**
     * 是否为工单处理/受理/管理员角色（可查看内部备注与内部附件）。
     */
    private boolean canSeeInternal(TicketEntity ticket) {
        if (UserContextHolder.isAdmin()) {
            return true;
        }
        Integer userId = UserContextHolder.userId();
        if (userId != null && userId.equals(ticket.getAssigneeId())) {
            return true;
        }
        return StpUtil.hasPermission("ticket:handle") || StpUtil.hasPermission("ticket:accept");
    }

    private TicketEntity requireTicket(Integer id) {
        Integer tenantId = UserContextHolder.current().getTenantId();
        TicketEntity entity = ticketMapper.selectOne(Wrappers.<TicketEntity>lambdaQuery()
                .eq(TicketEntity::getId, id)
                .eq(TicketEntity::getTenantId, tenantId == null ? "" : String.valueOf(tenantId))
                );
        if (entity == null) {
            throw new BusinessException("ticket.not.found");
        }
        return entity;
    }
}
