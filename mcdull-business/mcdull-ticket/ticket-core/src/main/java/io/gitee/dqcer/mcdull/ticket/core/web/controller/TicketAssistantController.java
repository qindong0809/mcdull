package io.gitee.dqcer.mcdull.ticket.core.web.controller;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.assistant.api.model.vo.AssistantAdviceVO;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.web.basic.BasicController;
import io.gitee.dqcer.mcdull.ticket.core.web.service.ITicketAssistantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 工单 AI 处理建议入口（只读、仅建议、best-effort）。
 */
@Tag(name = "Ticket assistant")
@RestController
@RequestMapping("/ticket")
public class TicketAssistantController extends BasicController {

    @Resource
    private ITicketAssistantService assistantService;

    @Operation(summary = "获取 AI 处理建议")
    @GetMapping("/tickets/{id}/ai-suggestion")
    @SaCheckEL("stp.checkPermission('ticket:read')")
    public Result<AssistantAdviceVO> suggest(@PathVariable("id") Integer id) {
        return Result.success(assistantService.suggest(id));
    }
}
