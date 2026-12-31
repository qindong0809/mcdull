package io.gitee.dqcer.mcdull.system.api.service.fallback;

import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.api.service.TenantDataSourceApi;
import io.gitee.dqcer.mcdull.system.api.vo.RemoteDataSourceKeyVO;
import io.gitee.dqcer.mcdull.system.api.vo.TenantRoutingDecisionVO;
import io.gitee.dqcer.mcdull.system.api.vo.TenantTaskDataSourceVO;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * 租户数据源 Feign 降级：system 不可用或接口未实现时返回失败，
 * 由 SPI 适配器捕获后 fail-closed / fail-fast。
 * <p>
 * 类型由 {@code @RpcClient(fallback = ...)} 引用，实例由 system-starter 注册。
 *
 * <p>日志只打印方法名，绝不打印密钥内容。</p>
 *
 * @author dqcer
 */
@Slf4j
public class TenantDataSourceApiFallback implements TenantDataSourceApi {

    @Override
    public InnerResult<TenantRoutingDecisionVO> getDataSourceRouting(String userId,
                                                                     Integer tenantId,
                                                                     Boolean administratorFlag) {
        LogHelp.error(log, "TenantDataSourceApiFallback#getDataSourceRouting: {}, {}", userId, tenantId);
        return InnerResult.hystrixFallBack();
    }

    @Override
    public InnerResult<RemoteDataSourceKeyVO> getDataSourceKey() {
        LogHelp.error(log, "TenantDataSourceApiFallback#getDataSourceKey");
        return InnerResult.hystrixFallBack();
    }

    @Override
    public InnerResult<List<TenantTaskDataSourceVO>> getDataSourceForTasks(String applicationCode) {
        LogHelp.error(log, "TenantDataSourceApiFallback#getDataSourceForTasks: app={}", applicationCode);
        return InnerResult.hystrixFallBack();
    }

    @Override
    public InnerResult<TenantRoutingDecisionVO> getDataSourceForInternal(Integer tenantId) {
        LogHelp.error(log, "TenantDataSourceApiFallback#getDataSourceForInternal: tenantId={}", tenantId);
        return InnerResult.hystrixFallBack();
    }
}
