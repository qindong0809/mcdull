package io.gitee.dqcer.mcdull.assistant.core.web.controller;

import io.gitee.dqcer.mcdull.assistant.api.model.dto.TicketAdviceQueryDTO;
import io.gitee.dqcer.mcdull.assistant.api.model.vo.AssistantAdviceVO;
import io.gitee.dqcer.mcdull.assistant.api.service.def.AssistantAdviceApiDef;
import io.gitee.dqcer.mcdull.assistant.core.web.service.IAssistantAdviceService;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.RestController;

/**
 * 内部 Feign 服务端点：仅对业务服务开放（Same-Token），不接受前端直连。
 */
@Tag(name = "Assistant advice")
@RestController
public class AssistantAdviceController implements AssistantAdviceApiDef {

    @Resource
    private IAssistantAdviceService adviceService;

    @Override
    @Operation(summary = "工单处理建议（只读、仅建议）")
    public InnerResult<AssistantAdviceVO> suggest(TicketAdviceQueryDTO dto) {
        return InnerResult.success(adviceService.suggest(dto));
    }
}
