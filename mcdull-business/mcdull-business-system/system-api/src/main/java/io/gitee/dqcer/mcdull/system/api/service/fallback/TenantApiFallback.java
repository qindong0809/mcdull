package io.gitee.dqcer.mcdull.system.api.service.fallback;

import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.api.service.TenantApi;
import io.gitee.dqcer.mcdull.system.api.vo.EnabledTenantVO;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * 租户枚举 Feign 降级：system 不可用时返回失败，由调用方决定跳过本轮扫描。
 *
 * <p>类型由 {@code @RpcClient(fallback = ...)} 引用，实例由 system-starter 注册。</p>
 *
 * @author dqcer
 */
@Slf4j
public class TenantApiFallback implements TenantApi {

    @Override
    public InnerResult<List<EnabledTenantVO>> listEnabled() {
        LogHelp.error(log, "TenantApiFallback#listEnabled");
        return InnerResult.hystrixFallBack();
    }
}
