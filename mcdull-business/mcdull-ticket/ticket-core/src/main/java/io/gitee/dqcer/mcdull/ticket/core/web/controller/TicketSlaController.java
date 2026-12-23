package io.gitee.dqcer.mcdull.ticket.core.web.controller;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.web.basic.BasicController;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketSlaPolicyDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketSlaMonitorVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketSlaPolicyVO;
import io.gitee.dqcer.mcdull.ticket.core.web.service.ITicketSlaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * SLA 策略与监控接口（Ticket V2.2 第 14.3/14.4 节）。
 */
@Tag(name = "Ticket SLA")
@RestController
@RequestMapping("/ticket")
public class TicketSlaController extends BasicController {

    @Resource
    private ITicketSlaService ticketSlaService;

    @Operation(summary = "保存 SLA 策略")
    @PostMapping("/config/sla-policies")
    @SaCheckEL("stp.checkPermission('ticket:admin:sla')")
    public Result<Integer> savePolicy(@RequestBody @Valid TicketSlaPolicyDTO dto) {
        return Result.success(ticketSlaService.savePolicy(dto));
    }

    @Operation(summary = "SLA 策略列表")
    @GetMapping("/config/sla-policies")
    @SaCheckEL("stp.checkPermission('ticket:admin:sla')")
    public Result<List<TicketSlaPolicyVO>> listPolicies() {
        return Result.success(ticketSlaService.listPolicies());
    }

    @Operation(summary = "SLA 监控")
    @GetMapping("/workspace/sla")
    @SaCheckEL("stp.checkPermission('ticket:workspace')")
    public Result<List<TicketSlaMonitorVO>> monitor() {
        return Result.success(ticketSlaService.monitor());
    }
}
