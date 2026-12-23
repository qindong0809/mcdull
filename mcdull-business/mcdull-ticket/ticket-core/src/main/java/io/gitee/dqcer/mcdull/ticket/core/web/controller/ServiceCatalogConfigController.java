package io.gitee.dqcer.mcdull.ticket.core.web.controller;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.web.basic.BasicController;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.ServiceCatalogDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.ServiceCategoryDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.ServiceCatalogVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.ServiceCategoryVO;
import io.gitee.dqcer.mcdull.ticket.core.web.service.IServiceCatalogConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 服务目录管理接口（Ticket V2.2 第 14.4 节）。
 */
@Tag(name = "Ticket service catalog config")
@RestController
@RequestMapping("/ticket/config/catalog")
public class ServiceCatalogConfigController extends BasicController {

    @Resource
    private IServiceCatalogConfigService serviceCatalogConfigService;

    @Operation(summary = "保存服务分类")
    @PostMapping("/categories")
    @SaCheckEL("stp.checkPermission('ticket:admin:catalog')")
    public Result<Integer> saveCategory(@RequestBody @Valid ServiceCategoryDTO dto) {
        return Result.success(serviceCatalogConfigService.saveCategory(dto));
    }

    @Operation(summary = "服务分类列表")
    @GetMapping("/categories")
    @SaCheckEL("stp.checkPermission('ticket:admin:catalog')")
    public Result<List<ServiceCategoryVO>> listCategories() {
        return Result.success(serviceCatalogConfigService.listCategoriesForAdmin());
    }

    @Operation(summary = "保存服务项")
    @PostMapping("/services")
    @SaCheckEL("stp.checkPermission('ticket:admin:catalog')")
    public Result<Integer> saveService(@RequestBody @Valid ServiceCatalogDTO dto) {
        return Result.success(serviceCatalogConfigService.saveService(dto));
    }

    @Operation(summary = "服务项列表")
    @GetMapping("/services")
    @SaCheckEL("stp.checkPermission('ticket:admin:catalog')")
    public Result<List<ServiceCatalogVO>> listServices(@RequestParam(value = "categoryId", required = false) Integer categoryId) {
        return Result.success(serviceCatalogConfigService.listServicesForAdmin(categoryId));
    }
}
