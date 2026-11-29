package io.gitee.dqcer.mcdull.system.facade.service.hystrix;

import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.facade.service.TenantDataSourceApi;
import io.gitee.dqcer.mcdull.system.facade.vo.RemoteDataSourceKeyVO;
import io.gitee.dqcer.mcdull.system.facade.vo.TenantRoutingDecisionVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 租户数据源 Feign 降级：system 不可用或接口未实现时返回失败，
 * 由 SPI 适配器捕获后 fail-closed / fail-fast。
 *
 * <p>日志只打印方法名，绝不打印密钥内容。</p>
 *
 * @author dqcer
 */
@Slf4j
@Component
public class TenantDataSourceApiHystrix implements TenantDataSourceApi {

    @Override
    public InnerResult<TenantRoutingDecisionVO> getDataSourceRouting(String userId,
                                                                     Integer tenantId,
                                                                     Boolean administratorFlag) {
        LogHelp.error(log, "TenantDataSourceApiHystrix#getDataSourceRouting: {}, {}", userId, tenantId);
        return InnerResult.hystrixFallBack();
    }

    @Override
    public InnerResult<RemoteDataSourceKeyVO> getDataSourceKey() {
        LogHelp.error(log, "TenantDataSourceApiHystrix#getDataSourceKey");
        return InnerResult.hystrixFallBack();
    }
}
