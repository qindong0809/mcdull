package io.gitee.dqcer.mcdull.assistant.api.service.def;

import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.assistant.api.model.dto.TicketAdviceQueryDTO;
import io.gitee.dqcer.mcdull.assistant.api.model.vo.AssistantAdviceVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * AI 处理建议契约（工单服务 → assistant 同步 Feign，只读、仅建议）。
 */
public interface AssistantAdviceApiDef {

    @PostMapping(GlobalConstant.INNER_API + "/assistant/advice/suggest")
    InnerResult<AssistantAdviceVO> suggest(@RequestBody @Valid TicketAdviceQueryDTO dto);
}
