package io.gitee.dqcer.mcdull.system.core.web.service;

import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.system.core.model.dto.TenantAddDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.TenantQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.TenantUpdateDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.TenantEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.DatasourceOptionVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.TenantDetailVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.TenantVO;

import java.util.List;
import java.util.Set;

public interface ITenantService {
    PagedVO<TenantVO> queryPage(TenantQueryDTO dto);

    TenantDetailVO detail(Integer id);

    void add(TenantAddDTO dto);

    void update(TenantUpdateDTO dto);

    void changeStatus(Integer id, Boolean inactive);

    void delete(Integer id);

    List<DatasourceOptionVO> datasourceOptions();

    TenantEntity getEntity(Integer id);

    Set<Integer> authorizedTenantIds(Integer userId);
}
