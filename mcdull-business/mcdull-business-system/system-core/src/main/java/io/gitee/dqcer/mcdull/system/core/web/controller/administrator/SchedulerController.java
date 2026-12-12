package io.gitee.dqcer.mcdull.system.core.web.controller.administrator;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.web.basic.BasicController;
import io.gitee.dqcer.mcdull.system.core.model.dto.SchedulerHistoryQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.SchedulerLostDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.SchedulerTaskNameDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.SchedulerTaskQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.SchedulerExecutionVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.SchedulerTaskVO;
import io.gitee.dqcer.mcdull.system.core.web.service.ISchedulerAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 平台端定时任务管理控制器。
 *
 * @author dqcer
 */
@Tag(name = "定时任务管理")
@RestController
@RequestMapping(GlobalConstant.ADMINISTRATOR_PATH)
public class SchedulerController extends BasicController {

    @Resource
    private ISchedulerAdminService schedulerAdminService;

    @Operation(summary = "任务列表")
    @PostMapping("/scheduler/task/query")
    @SaCheckEL("stpAdmin.checkPermission('platform:scheduler:task:query')")
    public Result<PagedVO<SchedulerTaskVO>> queryTasks(@Validated @RequestBody SchedulerTaskQueryDTO dto) {
        return Result.success(schedulerAdminService.queryTasks(dto));
    }

    @Operation(summary = "执行记录")
    @PostMapping("/scheduler/history/query")
    @SaCheckEL("stpAdmin.checkPermission('platform:scheduler:history:query')")
    public Result<PagedVO<SchedulerExecutionVO>> queryHistory(@Validated @RequestBody SchedulerHistoryQueryDTO dto) {
        return Result.success(schedulerAdminService.queryHistory(dto));
    }

    @Operation(summary = "立即触发")
    @PostMapping("/scheduler/task/trigger")
    @SaCheckEL("stpAdmin.checkPermission('platform:scheduler:task:trigger')")
    public Result<Boolean> trigger(@Valid @RequestBody SchedulerTaskNameDTO dto) {
        schedulerAdminService.trigger(dto.getTaskName());
        return Result.success(true);
    }

    @Operation(summary = "暂停任务")
    @PostMapping("/scheduler/task/pause")
    @SaCheckEL("stpAdmin.checkPermission('platform:scheduler:task:pause')")
    public Result<Boolean> pause(@Valid @RequestBody SchedulerTaskNameDTO dto) {
        schedulerAdminService.pause(dto.getTaskName());
        return Result.success(true);
    }

    @Operation(summary = "恢复任务")
    @PostMapping("/scheduler/task/resume")
    @SaCheckEL("stpAdmin.checkPermission('platform:scheduler:task:resume')")
    public Result<Boolean> resume(@Valid @RequestBody SchedulerTaskNameDTO dto) {
        schedulerAdminService.resume(dto.getTaskName());
        return Result.success(true);
    }

    @Operation(summary = "清理过期执行记录")
    @PostMapping("/scheduler/history/purge")
    @SaCheckEL("stpAdmin.checkPermission('platform:scheduler:history:purge')")
    public Result<Integer> purgeHistory() {
        return Result.success(schedulerAdminService.purgeHistory());
    }

    @Operation(summary = "清理超时卡死记录")
    @PostMapping("/scheduler/history/clean-lost")
    @SaCheckEL("stpAdmin.checkPermission('platform:scheduler:history:purge')")
    public Result<Integer> cleanLost(@Valid @RequestBody SchedulerLostDTO dto) {
        return Result.success(schedulerAdminService.cleanLost(dto.getTimeoutMs()));
    }
}
