package io.gitee.dqcer.mcdull.system.core.web.controller;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.system.core.model.dto.FileTaskCreateDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.UnzipInspectDTO;
import io.gitee.dqcer.mcdull.system.core.model.vo.FileTaskVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.UnzipInspectVO;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileArchiveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 压缩包服务端预检与解压接口。
 */
@RestController
@Tag(name = "文件解压")
public class FileArchiveController {

    @Resource
    private IFileArchiveService fileArchiveService;

    @Operation(summary = "ZIP 目录预检")
    @PostMapping("/file/unzip/inspect")
    @SaCheckEL("stp.checkPermission('system:support:file:unzip')")
    public Result<UnzipInspectVO> inspect(@RequestBody @Valid UnzipInspectDTO dto) {
        return Result.success(fileArchiveService.inspect(dto));
    }

    @Operation(summary = "创建服务端解压任务")
    @PostMapping("/file/unzip/tasks")
    @SaCheckEL("stp.checkPermission('system:support:file:unzip')")
    public Result<FileTaskVO> createTask(@RequestBody @Valid FileTaskCreateDTO dto) {
        return Result.success(fileArchiveService.createUnzipTask(dto));
    }
}
