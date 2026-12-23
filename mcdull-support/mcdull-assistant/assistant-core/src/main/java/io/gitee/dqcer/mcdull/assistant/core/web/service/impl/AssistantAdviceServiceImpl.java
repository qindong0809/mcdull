package io.gitee.dqcer.mcdull.assistant.core.web.service.impl;

import io.gitee.dqcer.mcdull.assistant.api.model.dto.TicketAdviceQueryDTO;
import io.gitee.dqcer.mcdull.assistant.api.model.vo.AssistantAdviceVO;
import io.gitee.dqcer.mcdull.assistant.core.domain.AssistantPrompt;
import io.gitee.dqcer.mcdull.assistant.core.web.service.IAssistantAdviceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 工单处理建议实现（Spring AI 单栈）。
 *
 * <p>不直连工单库、不参与工单事务；模型缺失或调用失败时降级返回固定文案，
 * 保证工单侧 best-effort 调用永不因 AI 不可用而失败。</p>
 */
@Slf4j
@Service
public class AssistantAdviceServiceImpl implements IAssistantAdviceService {

    @Autowired(required = false)
    private ChatClient chatClient;

    @Override
    public AssistantAdviceVO suggest(TicketAdviceQueryDTO dto) {
        if (chatClient == null) {
            return fallback();
        }
        try {
            String raw = chatClient.prompt()
                    .system(AssistantPrompt.SYSTEM)
                    .user(AssistantPrompt.userPrompt(dto.getTitle(), dto.getDescription(), dto.getStatus(),
                            dto.getPriority(), dto.getServiceName()))
                    .call()
                    .content();
            String summary = AssistantPrompt.extractSection(raw, AssistantPrompt.SUMMARY_MARK, AssistantPrompt.SUGGESTION_MARK);
            String suggestion = AssistantPrompt.extractSection(raw, AssistantPrompt.SUGGESTION_MARK, null);
            if (summary.isEmpty() && suggestion.isEmpty()) {
                log.warn("assistant.suggest.unparsable ticketId={}", dto.getTicketId());
                return fallback();
            }
            AssistantAdviceVO vo = new AssistantAdviceVO();
            vo.setSummary(summary.isEmpty() ? AssistantPrompt.FALLBACK_SUMMARY : summary);
            vo.setSuggestion(suggestion.isEmpty() ? AssistantPrompt.FALLBACK_SUGGESTION : suggestion);
            vo.setModel("zhipuai");
            return vo;
        } catch (Exception ex) {
            log.warn("assistant.suggest.error ticketId={}", dto.getTicketId(), ex);
            return fallback();
        }
    }

    private AssistantAdviceVO fallback() {
        AssistantAdviceVO vo = new AssistantAdviceVO();
        vo.setSummary(AssistantPrompt.FALLBACK_SUMMARY);
        vo.setSuggestion(AssistantPrompt.FALLBACK_SUGGESTION);
        vo.setModel("fallback");
        vo.setFallback(true);
        return vo;
    }
}
