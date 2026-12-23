package io.gitee.dqcer.mcdull.ticket.core.web.controller;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.web.basic.BasicController;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketActionDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketAssignDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketCreateDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketQueryDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketResolveDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketTransitionVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketVO;
import io.gitee.dqcer.mcdull.ticket.core.web.service.ITicketService;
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
 * 工单接口（Ticket V2.2 第 14.1 节，无审批闭环部分）。
 *
 * <p>租户、申请人从可信上下文注入，不接收客户端传入；每个端点有明确输入校验与权限注解。</p>
 */
@Tag(name = "Ticket")
@RestController
@RequestMapping("/ticket")
public class TicketController extends BasicController {

    @Resource
    private ITicketService ticketService;

    @Operation(summary = "创建工单")
    @PostMapping("/tickets")
    @SaCheckEL("stp.checkPermission('ticket:create')")
    public Result<Integer> create(@RequestBody @Valid TicketCreateDTO dto) {
        return Result.success(ticketService.create(dto));
    }

    @Operation(summary = "工单详情")
    @GetMapping("/tickets/{id}")
    @SaCheckEL("stp.checkPermission('ticket:read')")
    public Result<TicketVO> getDetail(@PathVariable("id") Integer id) {
        return Result.success(ticketService.getDetail(id));
    }

    @Operation(summary = "工单列表")
    @PostMapping("/tickets/list")
    @SaCheckEL("stp.checkPermission('ticket:read')")
    public Result<PagedVO<TicketVO>> getList(@RequestBody @Valid TicketQueryDTO dto) {
        return Result.success(ticketService.getList(dto));
    }

    @Operation(summary = "状态变更时间线")
    @GetMapping("/tickets/{id}/timeline")
    @SaCheckEL("stp.checkPermission('ticket:read')")
    public Result<List<TicketTransitionVO>> getTimeline(@PathVariable("id") Integer id) {
        return Result.success(ticketService.getTimeline(id));
    }

    @Operation(summary = "受理")
    @PostMapping("/tickets/{id}/accept")
    @SaCheckEL("stp.checkPermission('ticket:accept')")
    public Result<Void> accept(@PathVariable("id") Integer id, @RequestBody(required = false) TicketActionDTO dto) {
        ticketService.accept(id, dto == null ? new TicketActionDTO() : dto);
        return Result.success();
    }

    @Operation(summary = "拒绝")
    @PostMapping("/tickets/{id}/reject")
    @SaCheckEL("stp.checkPermission('ticket:accept')")
    public Result<Void> reject(@PathVariable("id") Integer id, @RequestBody @Valid TicketActionDTO dto) {
        ticketService.reject(id, dto);
        return Result.success();
    }

    @Operation(summary = "撤回")
    @PostMapping("/tickets/{id}/withdraw")
    @SaCheckEL("stp.checkPermission('ticket:create')")
    public Result<Void> withdraw(@PathVariable("id") Integer id, @RequestBody @Valid TicketActionDTO dto) {
        ticketService.withdraw(id, dto);
        return Result.success();
    }

    @Operation(summary = "分派")
    @PostMapping("/tickets/{id}/assign")
    @SaCheckEL("stp.checkPermission('ticket:assign')")
    public Result<Void> assign(@PathVariable("id") Integer id, @RequestBody @Valid TicketAssignDTO dto) {
        ticketService.assign(id, dto);
        return Result.success();
    }

    @Operation(summary = "转派")
    @PostMapping("/tickets/{id}/transfer")
    @SaCheckEL("stp.checkPermission('ticket:transfer')")
    public Result<Void> transfer(@PathVariable("id") Integer id, @RequestBody @Valid TicketAssignDTO dto) {
        ticketService.transfer(id, dto);
        return Result.success();
    }

    @Operation(summary = "挂起")
    @PostMapping("/tickets/{id}/suspend")
    @SaCheckEL("stp.checkPermission('ticket:handle')")
    public Result<Void> suspend(@PathVariable("id") Integer id, @RequestBody @Valid TicketActionDTO dto) {
        ticketService.suspend(id, dto);
        return Result.success();
    }

    @Operation(summary = "恢复")
    @PostMapping("/tickets/{id}/resume")
    @SaCheckEL("stp.checkPermission('ticket:handle')")
    public Result<Void> resume(@PathVariable("id") Integer id, @RequestBody(required = false) TicketActionDTO dto) {
        ticketService.resume(id, dto == null ? new TicketActionDTO() : dto);
        return Result.success();
    }

    @Operation(summary = "提交解决")
    @PostMapping("/tickets/{id}/resolve")
    @SaCheckEL("stp.checkPermission('ticket:handle')")
    public Result<Void> resolve(@PathVariable("id") Integer id, @RequestBody @Valid TicketResolveDTO dto) {
        ticketService.resolve(id, dto);
        return Result.success();
    }

    @Operation(summary = "确认解决")
    @PostMapping("/tickets/{id}/confirm")
    @SaCheckEL("stp.checkPermission('ticket:confirm')")
    public Result<Void> confirm(@PathVariable("id") Integer id, @RequestBody(required = false) TicketActionDTO dto) {
        ticketService.confirm(id, dto == null ? new TicketActionDTO() : dto);
        return Result.success();
    }

    @Operation(summary = "验收驳回至处理中")
    @PostMapping("/tickets/{id}/reject-to-handle")
    @SaCheckEL("stp.checkPermission('ticket:confirm')")
    public Result<Void> rejectToHandle(@PathVariable("id") Integer id, @RequestBody @Valid TicketActionDTO dto) {
        ticketService.rejectToHandle(id, dto);
        return Result.success();
    }

    @Operation(summary = "关闭")
    @PostMapping("/tickets/{id}/close")
    @SaCheckEL("stp.checkPermission('ticket:close')")
    public Result<Void> close(@PathVariable("id") Integer id, @RequestBody(required = false) TicketActionDTO dto) {
        ticketService.close(id, dto == null ? new TicketActionDTO() : dto);
        return Result.success();
    }

    @Operation(summary = "重开")
    @PostMapping("/tickets/{id}/reopen")
    @SaCheckEL("stp.checkPermission('ticket:reopen')")
    public Result<Void> reopen(@PathVariable("id") Integer id, @RequestBody @Valid TicketActionDTO dto) {
        ticketService.reopen(id, dto);
        return Result.success();
    }
}
