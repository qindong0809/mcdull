package io.gitee.dqcer.mcdull.system.core.web.controller;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.system.core.model.entity.FileTaskEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.FileTaskEntryVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.FileTaskVO;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileTaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 文件任务查询与控制接口。
 */
@RestController
@Tag(name = "文件任务中心")
@RequestMapping({"", GlobalConstant.ADMINISTRATOR_PATH})
public class FileTaskController {

    @Resource
    private IFileTaskService fileTaskService;

    @Operation(summary = "查询任务状态")
    @GetMapping("/file/tasks/{taskNo}")
    @SaCheckEL("stp.hasPermission('platform:support:file:task:query') or stpAdmin.hasPermission('platform:support:file:task:query')")
    public Result<FileTaskVO> get(@PathVariable String taskNo) {
        FileTaskEntity entity = fileTaskService.getByTaskNo(taskNo);
        if (entity == null) {
            return Result.success(null);
        }
        return Result.success(fileTaskService.toVO(entity));
    }

    @Operation(summary = "查询任务条目")
    @GetMapping("/file/tasks/{taskNo}/entries")
    @SaCheckEL("stp.hasPermission('platform:support:file:task:query') or stpAdmin.hasPermission('platform:support:file:task:query')")
    public Result<List<FileTaskEntryVO>> entries(@PathVariable String taskNo) {
        FileTaskEntity entity = fileTaskService.getByTaskNo(taskNo);
        if (entity == null) {
            return Result.success(List.of());
        }
        return Result.success(fileTaskService.listEntries(entity.getId()));
    }

    @Operation(summary = "取消任务")
    @PostMapping("/file/tasks/{taskNo}/cancel")
    @SaCheckEL("stp.hasPermission('platform:support:file:task:cancel') or stpAdmin.hasPermission('platform:support:file:task:cancel')")
    public Result<Boolean> cancel(@PathVariable String taskNo) {
        fileTaskService.cancel(taskNo);
        return Result.success(true);
    }
}
