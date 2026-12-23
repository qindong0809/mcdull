package io.gitee.dqcer.mcdull.ticket.core.web.controller;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.web.basic.BasicController;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketTypeDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketTypeVO;
import io.gitee.dqcer.mcdull.ticket.core.web.service.ITicketTypeService;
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
 * 工单类型配置接口（Ticket V2.2 第 14.4 节）。
 */
@Tag(name = "Ticket type config")
@RestController
@RequestMapping("/ticket/config/types")
public class TicketTypeController extends BasicController {

    @Resource
    private ITicketTypeService ticketTypeService;

    @Operation(summary = "保存工单类型")
    @PostMapping
    @SaCheckEL("stp.checkPermission('ticket:admin:type')")
    public Result<Integer> save(@RequestBody @Valid TicketTypeDTO dto) {
        return Result.success(ticketTypeService.save(dto));
    }

    @Operation(summary = "工单类型列表")
    @GetMapping("/list")
    @SaCheckEL("stp.checkPermission('ticket:admin:type')")
    public Result<List<TicketTypeVO>> list() {
        return Result.success(ticketTypeService.list());
    }
}
