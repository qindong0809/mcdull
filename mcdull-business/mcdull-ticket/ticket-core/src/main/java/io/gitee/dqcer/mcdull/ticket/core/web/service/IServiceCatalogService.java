package io.gitee.dqcer.mcdull.ticket.core.web.service;

import io.gitee.dqcer.mcdull.ticket.core.model.vo.ServiceCatalogVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.ServiceCategoryVO;

import java.util.List;

/**
 * 服务目录查询服务（员工自助门户）。
 */
public interface IServiceCatalogService {

    List<ServiceCategoryVO> listCategories();

    List<ServiceCatalogVO> listServices(Integer categoryId);
}
