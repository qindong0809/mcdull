package io.gitee.dqcer.mcdull.ticket.core.web.service;

import io.gitee.dqcer.mcdull.ticket.core.model.dto.ServiceCatalogDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.ServiceCategoryDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.ServiceCatalogVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.ServiceCategoryVO;

import java.util.List;

/**
 * 服务目录配置服务（管理员侧）。
 */
public interface IServiceCatalogConfigService {

    Integer saveCategory(ServiceCategoryDTO dto);

    List<ServiceCategoryVO> listCategoriesForAdmin();

    Integer saveService(ServiceCatalogDTO dto);

    List<ServiceCatalogVO> listServicesForAdmin(Integer categoryId);
}
