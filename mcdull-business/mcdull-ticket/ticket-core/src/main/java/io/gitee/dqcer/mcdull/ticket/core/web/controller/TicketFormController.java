package io.gitee.dqcer.mcdull.ticket.core.web.controller;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.web.basic.BasicController;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketFormDefinitionDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketFormVersionDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketFormDefinitionVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketFormSnapshotVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketFormVersionVO;
import io.gitee.dqcer.mcdull.ticket.core.web.service.ITicketFormService;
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
 * 表单定义、版本与历史回放接口（Ticket V2.2 第 14.4 节）。
 */
@Tag(name = "Ticket form config")
@RestController
@RequestMapping("/ticket/config/forms")
public class TicketFormController extends BasicController {

    @Resource
    private ITicketFormService ticketFormService;

    @Operation(summary = "保存表单定义")
    @PostMapping("/definitions")
    @SaCheckEL("stp.checkPermission('ticket:admin:form')")
    public Result<Integer> saveDefinition(@RequestBody @Valid TicketFormDefinitionDTO dto) {
        return Result.success(ticketFormService.saveDefinition(dto));
    }

    @Operation(summary = "表单定义列表")
    @GetMapping("/definitions")
    @SaCheckEL("stp.checkPermission('ticket:admin:form')")
    public Result<List<TicketFormDefinitionVO>> listDefinitions() {
        return Result.success(ticketFormService.listDefinitions());
    }

    @Operation(summary = "保存草稿/发布版本")
    @PostMapping("/versions")
    @SaCheckEL("stp.checkPermission('ticket:admin:form')")
    public Result<Integer> saveVersion(@RequestBody @Valid TicketFormVersionDTO dto) {
        return Result.success(ticketFormService.saveVersion(dto));
    }

    @Operation(summary = "表单版本列表")
    @GetMapping("/definitions/{definitionId}/versions")
    @SaCheckEL("stp.checkPermission('ticket:admin:form')")
    public Result<List<TicketFormVersionVO>> listVersions(@PathVariable("definitionId") Integer definitionId) {
        return Result.success(ticketFormService.listVersions(definitionId));
    }

    @Operation(summary = "表单版本详情（设计器加载）")
    @GetMapping("/versions/{versionId}")
    @SaCheckEL("stp.checkPermission('ticket:admin:form')")
    public Result<TicketFormVersionVO> getVersion(@PathVariable("versionId") Integer versionId) {
        return Result.success(ticketFormService.getVersion(versionId));
    }

    @Operation(summary = "工单动态表单快照（历史回放）")
    @GetMapping("/tickets/{ticketId}/snapshot")
    @SaCheckEL("stp.checkPermission('ticket:read')")
    public Result<TicketFormSnapshotVO> getTicketFormSnapshot(@PathVariable("ticketId") Integer ticketId) {
        return Result.success(ticketFormService.getTicketFormSnapshot(ticketId));
    }
}
