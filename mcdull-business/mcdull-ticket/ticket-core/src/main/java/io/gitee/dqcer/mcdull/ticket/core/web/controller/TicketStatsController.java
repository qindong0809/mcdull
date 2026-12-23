package io.gitee.dqcer.mcdull.ticket.core.web.controller;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.web.basic.BasicController;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketMySummaryVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketOverviewVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketTeamVO;
import io.gitee.dqcer.mcdull.ticket.core.web.service.ITicketStatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 统计读模型 HTTP 入口（阶段五：门户与运营工作台）。
 */
@Tag(name = "Ticket stats")
@RestController
@RequestMapping("/ticket")
public class TicketStatsController extends BasicController {

    @Resource
    private ITicketStatsService statsService;

    @Operation(summary = "运营总览")
    @GetMapping("/stats/overview")
    @SaCheckEL("stp.checkPermission('ticket:workspace')")
    public Result<TicketOverviewVO> overview() {
        return Result.success(statsService.overview());
    }

    @Operation(summary = "团队运营统计")
    @GetMapping("/stats/team")
    @SaCheckEL("stp.checkPermission('ticket:workspace')")
    public Result<TicketTeamVO> team() {
        return Result.success(statsService.team());
    }

    @Operation(summary = "我的申请概览")
    @GetMapping("/stats/my-summary")
    @SaCheckEL("stp.checkPermission('ticket:read')")
    public Result<TicketMySummaryVO> mySummary() {
        return Result.success(statsService.mySummary());
    }
}
