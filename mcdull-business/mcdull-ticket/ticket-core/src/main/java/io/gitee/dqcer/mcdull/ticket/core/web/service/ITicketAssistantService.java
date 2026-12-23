package io.gitee.dqcer.mcdull.ticket.core.web.service;

import io.gitee.dqcer.mcdull.assistant.api.model.vo.AssistantAdviceVO;

/**
 * 工单侧 AI 建议查询（只读，AI 不可用返回 null）。
 */
public interface ITicketAssistantService {

    AssistantAdviceVO suggest(Integer ticketId);
}
