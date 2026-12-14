package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import io.gitee.dqcer.mcdull.system.core.model.vo.TenantInitProgressVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.TenantTaskVO;
import io.gitee.dqcer.mcdull.system.core.web.manager.TenantInitExecutor;
import io.gitee.dqcer.mcdull.system.core.web.service.ITenantInitService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

@Service
public class TenantInitServiceImpl implements ITenantInitService {

    @Resource
    private TenantInitExecutor executor;

    @Override
    public TenantTaskVO start(Integer tenantId, Boolean force) {
        return executor.start(tenantId, Boolean.TRUE.equals(force));
    }

    @Override
    public TenantInitProgressVO snapshot(String taskNo) {
        return executor.snapshot(taskNo);
    }
}
