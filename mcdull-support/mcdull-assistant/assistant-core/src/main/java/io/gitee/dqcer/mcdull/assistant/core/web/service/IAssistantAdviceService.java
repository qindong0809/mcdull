package io.gitee.dqcer.mcdull.assistant.core.web.service;

import io.gitee.dqcer.mcdull.assistant.api.model.dto.TicketAdviceQueryDTO;
import io.gitee.dqcer.mcdull.assistant.api.model.vo.AssistantAdviceVO;

/**
 * 工单处理建议应用服务（只读，仅输出建议）。
 */
public interface IAssistantAdviceService {

    AssistantAdviceVO suggest(TicketAdviceQueryDTO dto);
}
