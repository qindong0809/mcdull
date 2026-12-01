package io.gitee.dqcer.mcdull.system.api.service.fallback;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.system.api.service.ConfigApi;
import io.gitee.dqcer.mcdull.system.api.vo.RemoteConfigVO;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;

/**
 * 系统配置远程调用降级。
 * <p>
 * 类型由 {@code @RpcClient(fallback = ...)} 引用，实例由 system-starter 注册。
 *
 * @author dqcer
 */
@Slf4j
public class ConfigApiFallback implements ConfigApi {

    @Override
    public InnerResult<List<RemoteConfigVO>> getList() {
        LogHelp.error(log, "ConfigApiFallback#getList");
        return InnerResult.hystrixFallBack();
    }

    @Override
    public InnerResult<Map<String, RemoteConfigVO>> getMapByKeyList(List<String> keyList) {
        LogHelp.error(log, "ConfigApiFallback#getMapByKeyList: {}", keyList);
        return InnerResult.hystrixFallBack();
    }
}
