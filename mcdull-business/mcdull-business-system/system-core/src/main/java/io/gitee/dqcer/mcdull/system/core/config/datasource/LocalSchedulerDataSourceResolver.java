package io.gitee.dqcer.mcdull.system.core.config.datasource;

import io.gitee.dqcer.mcdull.framework.spi.datasource.SchedulerDataSourceResolver;
import io.gitee.dqcer.mcdull.framework.spi.datasource.SchedulerRoutingDecision;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

/**
 * system 本地的调度库数据源解析实现。
 *
 * <p>system 自身管理库连接是规范允许的唯一本地例外；其它业务服务使用 system-starter
 * 提供的远程实现。</p>
 *
 * @author dqcer
 */
public class LocalSchedulerDataSourceResolver implements SchedulerDataSourceResolver {

    private static final String DEFAULT_DRIVER_CLASS_NAME = "com.mysql.cj.jdbc.Driver";

    private final Environment environment;

    public LocalSchedulerDataSourceResolver(Environment environment) {
        this.environment = environment;
    }

    @Override
    public SchedulerRoutingDecision resolve(String datasourceCode) {
        String code = StringUtils.hasText(datasourceCode)
                ? datasourceCode : PLATFORM_SCHEDULER_CODE;
        if (!PLATFORM_SCHEDULER_CODE.equals(code)) {
            throw new IllegalStateException("unsupported scheduler datasource code: " + code);
        }

        String url = environment.getProperty("spring.datasource.url");
        String username = environment.getProperty("spring.datasource.username");
        String password = environment.getProperty("spring.datasource.password");
        String driverClassName = environment.getProperty("spring.datasource.driver-class-name");
        if (!StringUtils.hasText(url) || !StringUtils.hasText(username)) {
            throw new IllegalStateException("system platform datasource is not configured");
        }

        return new SchedulerRoutingDecision(
                code,
                "PLATFORM",
                url,
                username,
                password == null ? "" : password,
                StringUtils.hasText(driverClassName) ? driverClassName : DEFAULT_DRIVER_CLASS_NAME);
    }
}
