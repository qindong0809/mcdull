package io.gitee.dqcer.mcdull.system.core.web.service;

import io.gitee.dqcer.mcdull.system.core.model.vo.TenantInitProgressVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.TenantTaskVO;

public interface ITenantInitService {
    TenantTaskVO start(Integer tenantId, Boolean force);

    TenantInitProgressVO snapshot(String taskNo);
}
