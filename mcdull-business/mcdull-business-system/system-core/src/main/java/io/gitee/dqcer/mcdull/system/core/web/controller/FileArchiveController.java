package io.gitee.dqcer.mcdull.system.core.web.controller;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.system.core.model.dto.UnzipEntryTokenDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.UnzipExportDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.UnzipInspectDTO;
import io.gitee.dqcer.mcdull.system.core.model.vo.ArchiveTokenVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.UnzipInspectVO;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileArchiveService;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileArchiveTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 压缩包临时浏览、预览、下载接口。所有操作不写文件库。
 */
@RestController
@Tag(name = "文件解压")
@RequestMapping({"", GlobalConstant.ADMINISTRATOR_PATH})
public class FileArchiveController {

    @Resource
    private IFileArchiveService fileArchiveService;
    @Resource
    private IFileArchiveTokenService fileArchiveTokenService;

    @Operation(summary = "ZIP 目录预检")
    @PostMapping("/file/unzip/inspect")
    @SaCheckEL("stp.hasPermission('platform:support:file:unzip') or stpAdmin.hasPermission('platform:support:file:unzip')")
    public Result<UnzipInspectVO> inspect(@RequestBody @Valid UnzipInspectDTO dto) {
        return Result.success(fileArchiveService.inspect(dto));
    }

    @Operation(summary = "申请条目临时令牌")
    @PostMapping("/file/unzip/entry/token")
    @SaCheckEL("stp.hasPermission('platform:support:file:unzip') or stpAdmin.hasPermission('platform:support:file:unzip')")
    public Result<ArchiveTokenVO> entryToken(@RequestBody @Valid UnzipEntryTokenDTO dto) {
        return Result.success(fileArchiveTokenService.createEntryToken(dto));
    }

    @Operation(summary = "临时预览或下载单个条目")
    @GetMapping("/file/unzip/entry/content")
    public void entryContent(@RequestParam String token, HttpServletResponse response) {
        IFileArchiveTokenService.ArchiveContext context = fileArchiveTokenService.verify(token);
        fileArchiveService.writeEntry(context, response);
    }

    @Operation(summary = "申请多选临时导出令牌")
    @PostMapping("/file/unzip/export/token")
    @SaCheckEL("stp.hasPermission('platform:support:file:unzip') or stpAdmin.hasPermission('platform:support:file:unzip')")
    public Result<ArchiveTokenVO> exportToken(@RequestBody @Valid UnzipExportDTO dto) {
        return Result.success(fileArchiveTokenService.createExportToken(dto));
    }

    @Operation(summary = "临时打包下载选中条目")
    @GetMapping("/file/unzip/export")
    public void export(@RequestParam String token, HttpServletResponse response) {
        IFileArchiveTokenService.ArchiveContext context = fileArchiveTokenService.verify(token);
        fileArchiveService.writeExport(context, response);
    }
}
