package io.gitee.dqcer.mcdull.system.core.web.controller.administrator;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.web.basic.BasicController;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nImportConfirmDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nLanguageQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nLanguageSaveDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nMessageQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nMessageSaveDTO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.I18nImportPreviewVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.I18nLanguageVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.I18nMessageVO;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminI18nLanguageService;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminI18nMessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(GlobalConstant.ADMINISTRATOR_PATH + "/i18n")
@Tag(name = "Administrator I18n")
public class AdminI18nController extends BasicController {

    @Resource
    private IAdminI18nLanguageService languageService;

    @Resource
    private IAdminI18nMessageService messageService;

    @Operation(summary = "语言分页")
    @PostMapping("/language/query")
    @SaCheckEL("stpAdmin.checkPermission('administrator:i18n:read')")
    public Result<PagedVO<I18nLanguageVO>> languageQuery(@Valid @RequestBody I18nLanguageQueryDTO dto) {
        return Result.success(languageService.queryPage(dto));
    }

    @Operation(summary = "启用语言下拉")
    @GetMapping("/language/options")
    @SaCheckEL("stpAdmin.checkPermission('administrator:i18n:read')")
    public Result<List<I18nLanguageVO>> languageOptions() {
        return Result.success(languageService.queryOptions());
    }

    @Operation(summary = "新增/编辑语言")
    @PostMapping("/language/save")
    @SaCheckEL("stpAdmin.checkPermission('administrator:i18n:add')")
    public Result<Boolean> languageSave(@Valid @RequestBody I18nLanguageSaveDTO dto) {
        languageService.save(dto);
        return Result.success(true);
    }

    @Operation(summary = "删除语言")
    @PostMapping("/language/delete")
    @SaCheckEL("stpAdmin.checkPermission('administrator:i18n:delete')")
    public Result<Boolean> languageDelete(@RequestBody List<Integer> idList) {
        languageService.delete(idList);
        return Result.success(true);
    }

    @Operation(summary = "设置默认语言")
    @PostMapping("/language/default")
    @SaCheckEL("stpAdmin.checkPermission('administrator:i18n:edit')")
    public Result<Boolean> languageDefault(@RequestBody Map<String, Integer> request) {
        languageService.setDefault(request.get("id"));
        return Result.success(true);
    }

    @Operation(summary = "文案分页")
    @PostMapping("/message/query")
    @SaCheckEL("stpAdmin.checkPermission('administrator:i18n:read')")
    public Result<PagedVO<I18nMessageVO>> messageQuery(@Valid @RequestBody I18nMessageQueryDTO dto) {
        return Result.success(messageService.queryPage(dto));
    }

    @Operation(summary = "新增/编辑文案")
    @PostMapping("/message/save")
    @SaCheckEL("stpAdmin.checkPermission('administrator:i18n:add')")
    public Result<Boolean> messageSave(@Valid @RequestBody I18nMessageSaveDTO dto) {
        messageService.save(dto);
        return Result.success(true);
    }

    @Operation(summary = "删除文案")
    @PostMapping("/message/delete")
    @SaCheckEL("stpAdmin.checkPermission('administrator:i18n:delete')")
    public Result<Boolean> messageDelete(@RequestBody List<Integer> idList) {
        messageService.delete(idList);
        return Result.success(true);
    }

    @Operation(summary = "发布/取消发布")
    @PostMapping("/message/publish")
    @SaCheckEL("stpAdmin.checkPermission('administrator:i18n:publish')")
    public Result<Boolean> messagePublish(@RequestBody Map<String, Object> request) {
        @SuppressWarnings("unchecked")
        List<Integer> idList = (List<Integer>) request.get("ids");
        messageService.publish(idList, Boolean.TRUE.equals(request.get("publish")));
        return Result.success(true);
    }

    @Operation(summary = "缓存刷新")
    @GetMapping("/cache/refresh")
    @SaCheckEL("stpAdmin.checkPermission('administrator:i18n:refresh')")
    public Result<Boolean> cacheRefresh() {
        messageService.cleanCache();
        return Result.success(true);
    }

    @Operation(summary = "国际化文案包")
    @GetMapping("/bundle")
    public Result<Map<String, String>> bundle(@RequestParam String scope, @RequestParam String languageCode) {
        return Result.success(messageService.getBundle(scope, languageCode));
    }

    @Operation(summary = "启用语言下拉（公开）")
    @GetMapping("/public/language/options")
    public Result<List<I18nLanguageVO>> publicLanguageOptions() {
        return Result.success(languageService.queryOptions());
    }

    @Operation(summary = "导入前端 JSON 预览")
    @PostMapping(value = "/import/frontend", consumes = "multipart/form-data")
    @SaCheckEL("stpAdmin.checkPermission('administrator:i18n:import')")
    public Result<I18nImportPreviewVO> importFrontend(@RequestParam String applicationCode,
                                                      @RequestParam String languageCode,
                                                      @RequestParam("file") MultipartFile file) throws IOException {
        return Result.success(messageService.previewFrontend(applicationCode, languageCode, file.getBytes()));
    }

    @Operation(summary = "导入后端 properties 预览")
    @PostMapping(value = "/import/backend", consumes = "multipart/form-data")
    @SaCheckEL("stpAdmin.checkPermission('administrator:i18n:import')")
    public Result<I18nImportPreviewVO> importBackend(@RequestParam String applicationCode,
                                                     @RequestParam("file") MultipartFile file) throws IOException {
        return Result.success(messageService.previewBackend(applicationCode, file.getOriginalFilename(), file.getBytes()));
    }

    @Operation(summary = "导入 ZIP 预览")
    @PostMapping(value = "/import/zip", consumes = "multipart/form-data")
    @SaCheckEL("stpAdmin.checkPermission('administrator:i18n:import')")
    public Result<I18nImportPreviewVO> importZip(@RequestParam("file") MultipartFile file) throws IOException {
        return Result.success(messageService.previewZip(file.getBytes()));
    }

    @Operation(summary = "确认导入")
    @PostMapping("/import/confirm")
    @SaCheckEL("stpAdmin.checkPermission('administrator:i18n:import')")
    public Result<I18nImportPreviewVO> importConfirm(@Valid @RequestBody I18nImportConfirmDTO dto) {
        return Result.success(messageService.confirmImport(dto));
    }

    @Operation(summary = "导出 ZIP")
    @PostMapping("/export/zip")
    @SaCheckEL("stpAdmin.checkPermission('administrator:i18n:export')")
    public void exportZip(@Valid @RequestBody I18nMessageQueryDTO query, HttpServletResponse response) throws IOException {
        byte[] data = messageService.exportZip(query);
        response.setContentType("application/zip");
        response.setHeader("Content-Disposition", "attachment; filename=i18n-patch.zip");
        response.setContentLength(data.length);
        response.getOutputStream().write(data);
        response.flushBuffer();
    }
}
