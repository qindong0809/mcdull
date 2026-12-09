package io.gitee.dqcer.mcdull.system.core.web.def;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.framework.spi.datasource.SchedulerDataSourceResolver;
import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceCipher;
import io.gitee.dqcer.mcdull.system.api.service.PlatformDatasourceApi;
import io.gitee.dqcer.mcdull.system.api.vo.RemotePlatformDataSourceInfoVO;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RestController;

/**
 * 平台级数据源内部接口实现。
 *
 * <p>直接读取 system 自身管理库配置，密码经 {@link DataSourceCipher} 加密后下发。</p>
 *
 * @author dqcer
 */
@Primary
@RestController
public class PlatformDatasourceApiImpl implements PlatformDatasourceApi {

    private static final String DEFAULT_DRIVER_CLASS_NAME = "com.mysql.cj.jdbc.Driver";

    @Resource
    private Environment environment;

    @Resource
    private DataSourceCipher dataSourceCipher;

    @Override
    public InnerResult<RemotePlatformDataSourceInfoVO> getPlatformDatasource() {
        String url = environment.getProperty("spring.datasource.url");
        String username = environment.getProperty("spring.datasource.username");
        String password = environment.getProperty("spring.datasource.password");
        String driverClassName = environment.getProperty("spring.datasource.driver-class-name");
        if (!StringUtils.hasText(url) || !StringUtils.hasText(username)) {
            return InnerResult.error("system platform datasource is not configured");
        }

        RemotePlatformDataSourceInfoVO vo = new RemotePlatformDataSourceInfoVO();
        vo.setCode(SchedulerDataSourceResolver.PLATFORM_SCHEDULER_CODE);
        vo.setScope("PLATFORM");
        vo.setUrl(url);
        vo.setUsername(username);
        vo.setPassword(StringUtils.hasText(password) ? dataSourceCipher.encrypt(password) : "");
        vo.setDriverClassName(StringUtils.hasText(driverClassName) ? driverClassName : DEFAULT_DRIVER_CLASS_NAME);
        return InnerResult.success(vo);
    }
}
