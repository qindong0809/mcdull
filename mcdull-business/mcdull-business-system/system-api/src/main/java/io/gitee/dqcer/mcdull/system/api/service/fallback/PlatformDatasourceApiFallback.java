package io.gitee.dqcer.mcdull.system.api.service.fallback;

import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.api.service.PlatformDatasourceApi;
import io.gitee.dqcer.mcdull.system.api.vo.RemotePlatformDataSourceInfoVO;
import lombok.extern.slf4j.Slf4j;

/**
 * 平台级数据源 Feign 降级：system 不可用时返回失败，由 SPI 适配器 fail-fast。
 *
 * <p>日志只打印方法名，绝不打印连接信息。</p>
 *
 * @author dqcer
 */
@Slf4j
public class PlatformDatasourceApiFallback implements PlatformDatasourceApi {

    @Override
    public InnerResult<RemotePlatformDataSourceInfoVO> getPlatformDatasource() {
        LogHelp.error(log, "PlatformDatasourceApiFallback#getPlatformDatasource");
        return InnerResult.hystrixFallBack();
    }
}
