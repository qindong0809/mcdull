package io.gitee.dqcer.mcdull.blaze.web.controller;

import cn.dev33.satoken.annotation.SaCheckEL;
import cn.hutool.core.collection.ListUtil;
import io.gitee.dqcer.mcdull.blaze.model.bo.CertificateBO;
import io.gitee.dqcer.mcdull.blaze.model.dto.CertificateRequirementsAddDTO;
import io.gitee.dqcer.mcdull.blaze.model.dto.CertificateRequirementsQueryDTO;
import io.gitee.dqcer.mcdull.blaze.model.dto.CertificateRequirementsUpdateDTO;
import io.gitee.dqcer.mcdull.blaze.model.vo.CertificateRequirementsVO;
import io.gitee.dqcer.mcdull.blaze.web.service.ICertificateOrderReportService;
import io.gitee.dqcer.mcdull.blaze.web.service.ICertificateRequirementsService;
import io.gitee.dqcer.mcdull.blaze.util.CertificateUtil;
import io.gitee.dqcer.mcdull.framework.base.dto.ApproveDTO;
import io.gitee.dqcer.mcdull.framework.base.util.PageUtil;
import io.gitee.dqcer.mcdull.framework.base.vo.LabelValueVO;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author dqcer
 * @since 2025-01-07 21:32:34
 */
@RestController
@Tag(name = "证书需求表")
public class CertificateRequirementsController extends BlazeBasicController {

    @Resource
    private ICertificateRequirementsService certificateRequirementsService;
    @Resource
    private ICertificateOrderReportService certificateOrderReportService;

    @Operation(summary = "证书级别")
    @GetMapping("/CertificateRequirements/getCertificateLevelList")
    public Result<List<LabelValueVO<Integer, String>>> getCertificateLevelList() {
        Map<Integer, CertificateBO> certificateMap = CertificateUtil.getCertificateMap();
        List<LabelValueVO<Integer, String> > list = certificateMap.values().stream()
                .map(v -> new LabelValueVO<>(v.getCode(), v.getName())).collect(Collectors.toList());
        return Result.success(list);
    }

    @Operation(summary = "全部数据")
    @PostMapping("/CertificateRequirements/list")
    public Result<List<LabelValueVO<Integer, String>>> list() {
        return Result.success(certificateRequirementsService.all(true));
    }

    @Operation(summary = "专业")
    @GetMapping("/CertificateRequirements/getMajorList/{code}")
    public Result<List<LabelValueVO<Integer, String>>> getMajorList(@PathVariable(value = "code") Integer code) {
        Map<Integer, CertificateBO> certificateMap = CertificateUtil.getCertificateMap();
        return Result.success(certificateMap.get(code).getMajorList().stream()
                .map(v -> new LabelValueVO<>(v.getCode(), v.getName())).collect(Collectors.toList()));
    }

    @Operation(summary = "分页")
    @PostMapping("/CertificateRequirements/queryPage")
    public Result<PagedVO<CertificateRequirementsVO>> queryPage(@RequestBody @Valid CertificateRequirementsQueryDTO dto) {
        return Result.success(super.executeByPermission("system:blaze:certificate_requirements:approve", PageUtil.empty(dto), dto,
                r -> certificateRequirementsService.queryPage(r)));
    }

    @Operation(summary = "导出数据")
    @SaCheckEL("stp.checkPermission('system:blaze:certificate_requirements:export')")
    @PostMapping(value = "CertificateRequirements/list/record-export", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public void exportData(@RequestBody @Valid CertificateRequirementsQueryDTO dto) {
        super.executeByPermission("system:blaze:certificate_requirements:approve", true, dto,
                r -> certificateRequirementsService.exportData(r));
    }

    @Operation(summary = "导出数据企业pdf")
    @SaCheckEL("stp.checkPermission('system:blaze:certificate_requirements:export')")
    @PostMapping(value = "/{customerId}/blazeOrder/record-export-pdf", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public void getExportCustomerOrderDetailPdf(@PathVariable(value = "customerId") Integer customerId) throws IOException {
        certificateOrderReportService.getExportCustomerOrderDetailPdf(customerId);
    }

    @Operation(summary = "下载模板")
    @PostMapping(value = "CertificateRequirements/list/download-template", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public void downloadTemplate() {
        certificateRequirementsService.downloadTemplate();
    }

    @Operation(summary = "添加")
    @SaCheckEL("stp.checkPermission('system:blaze:certificate_requirements:write')")
    @PostMapping(value = "/CertificateRequirements/add", consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public Result<Boolean> add(@Valid CertificateRequirementsAddDTO dto,
                               @RequestPart(value = "file", required = false) List<MultipartFile> fileList) {
        certificateRequirementsService.insert(dto, fileList);
        return Result.success(true);
    }

    @Operation(summary = "复制")
    @SaCheckEL("stp.checkPermission('system:blaze:certificate_requirements:write')")
    @PostMapping(value = "/CertificateRequirements/{id}/copy")
    public Result<Integer> copy(@PathVariable(value = "id") Integer id) {
        return Result.success(super.locker(null,  () -> certificateRequirementsService.copy(id)));
    }

    @Operation(summary = "审批")
    @SaCheckEL("stp.checkPermission('system:blaze:certificate_requirements:approve')")
    @PostMapping("/CertificateRequirements/approve")
    public Result<Boolean> approve(@RequestBody @Valid ApproveDTO dto) {
        certificateRequirementsService.approve(dto);
        return Result.success(true);
    }


    @Operation(summary = "更新")
    @SaCheckEL("stp.checkPermission('system:blaze:certificate_requirements:write')")
    @PostMapping(value = "/CertificateRequirements/update", consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public Result<Boolean> update(@Valid CertificateRequirementsUpdateDTO dto,
                                  @RequestPart(value = "file", required = false) List<MultipartFile> fileList) {
        certificateRequirementsService.update(dto, fileList);
        return Result.success(true);
    }

    @Operation(summary = "批量删除")
    @SaCheckEL("stp.checkPermission('system:blaze:certificate_requirements:write')")
    @PostMapping("/CertificateRequirements/batchDelete")
    public Result<Boolean> batchDelete(@RequestBody List<Integer> idList) {
        certificateRequirementsService.batchDelete(idList);
        return Result.success(true);
    }

    @Operation(summary = "删除")
    @SaCheckEL("stp.checkPermission('system:blaze:certificate_requirements:write')")
    @GetMapping("/CertificateRequirements/delete/{id}")
    public Result<Boolean> batchDelete(@PathVariable(value = "id") Integer id) {
        certificateRequirementsService.batchDelete(ListUtil.of(id));
        return Result.success(true);
    }
}
