package io.gitee.dqcer.mcdull.system.core.web.service;

import io.gitee.dqcer.mcdull.system.core.model.vo.PortalOverviewVO;

public interface IPortalService {
    PortalOverviewVO overview(Integer tenantId);
}
