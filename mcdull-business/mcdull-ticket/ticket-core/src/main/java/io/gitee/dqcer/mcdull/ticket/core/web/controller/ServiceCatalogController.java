package io.gitee.dqcer.mcdull.ticket.core.web.controller;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.web.basic.BasicController;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.ServiceCatalogVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.ServiceCategoryVO;
import io.gitee.dqcer.mcdull.ticket.core.web.service.IServiceCatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 服务目录接口（员工门户，Ticket V2.2 第 14.2 节）。
 */
@Tag(name = "Ticket service catalog")
@RestController
@RequestMapping("/ticket/catalog")
public class ServiceCatalogController extends BasicController {

    @Resource
    private IServiceCatalogService serviceCatalogService;

    @Operation(summary = "服务分类")
    @GetMapping("/categories")
    @SaCheckEL("stp.checkPermission('ticket:read')")
    public Result<List<ServiceCategoryVO>> listCategories() {
        return Result.success(serviceCatalogService.listCategories());
    }

    @Operation(summary = "服务目录")
    @GetMapping("/services")
    @SaCheckEL("stp.checkPermission('ticket:read')")
    public Result<List<ServiceCatalogVO>> listServices(@RequestParam(value = "categoryId", required = false) Integer categoryId) {
        return Result.success(serviceCatalogService.listServices(categoryId));
    }
}
