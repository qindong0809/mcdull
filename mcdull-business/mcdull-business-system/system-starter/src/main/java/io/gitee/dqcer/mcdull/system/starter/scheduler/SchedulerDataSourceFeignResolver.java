package io.gitee.dqcer.mcdull.system.starter.scheduler;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.framework.spi.datasource.SchedulerDataSourceResolver;
import io.gitee.dqcer.mcdull.framework.spi.datasource.SchedulerRoutingDecision;
import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceCipher;
import io.gitee.dqcer.mcdull.system.api.service.PlatformDatasourceApi;
import io.gitee.dqcer.mcdull.system.api.vo.RemotePlatformDataSourceInfoVO;
import org.springframework.util.StringUtils;

/**
 * 调度库数据源远程解析实现。
 *
 * <p>业务服务通过 system-api 获取统一调度库描述符；密码在传输中保持密文，
 * 仅在本进程内解密后交给连接池。不做缓存，避免凭据轮换产生陈旧副本。</p>
 *
 * @author dqcer
 */
public class SchedulerDataSourceFeignResolver implements SchedulerDataSourceResolver {

    private final PlatformDatasourceApi platformDatasourceApi;

    private final DataSourceCipher dataSourceCipher;

    public SchedulerDataSourceFeignResolver(PlatformDatasourceApi platformDatasourceApi,
                                            DataSourceCipher dataSourceCipher) {
        this.platformDatasourceApi = platformDatasourceApi;
        this.dataSourceCipher = dataSourceCipher;
    }

    @Override
    public SchedulerRoutingDecision resolve(String datasourceCode) {
        String code = StringUtils.hasText(datasourceCode)
                ? datasourceCode : PLATFORM_SCHEDULER_CODE;
        if (!PLATFORM_SCHEDULER_CODE.equals(code)) {
            throw new IllegalStateException("unsupported scheduler datasource code: " + code);
        }

        InnerResult<RemotePlatformDataSourceInfoVO> result = platformDatasourceApi.getPlatformDatasource();
        if (result == null || !result.isOk()) {
            String detail = result == null
                    ? "null result"
                    : "code=" + result.getCode() + ", message=" + result.getMessage();
            throw new IllegalStateException("failed to fetch platform datasource from system: " + detail);
        }
        RemotePlatformDataSourceInfoVO vo = result.unwrap();
        if (vo == null || !StringUtils.hasText(vo.getUrl()) || !StringUtils.hasText(vo.getUsername())) {
            throw new IllegalStateException("platform datasource descriptor from system is incomplete");
        }
        if (!code.equals(vo.getCode()) || !"PLATFORM".equals(vo.getScope())) {
            throw new IllegalStateException("unexpected platform datasource descriptor: code=" + vo.getCode()
                    + ", scope=" + vo.getScope());
        }

        String password = StringUtils.hasText(vo.getPassword())
                ? dataSourceCipher.decrypt(vo.getPassword()) : "";
        return new SchedulerRoutingDecision(
                vo.getCode(),
                vo.getScope(),
                vo.getUrl(),
                vo.getUsername(),
                password,
                StringUtils.hasText(vo.getDriverClassName())
                        ? vo.getDriverClassName() : "com.mysql.cj.jdbc.Driver");
    }
}
