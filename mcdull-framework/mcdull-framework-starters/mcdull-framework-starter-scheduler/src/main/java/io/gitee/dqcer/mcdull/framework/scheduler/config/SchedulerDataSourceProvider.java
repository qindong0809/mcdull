package io.gitee.dqcer.mcdull.framework.scheduler.config;

import io.gitee.dqcer.mcdull.framework.spi.datasource.SchedulerDataSourceResolver;
import io.gitee.dqcer.mcdull.framework.spi.datasource.SchedulerRoutingDecision;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;

/**
 * 调度表库数据源提供者。
 *
 * <p>连接信息只从 {@link SchedulerDataSourceResolver} 获取；system 是唯一事实源。
 * 不读取本地连接串、不扫描容器 DataSource Bean、不使用业务租户路由数据源。</p>
 *
 * <p>不作为 {@link DataSource} 类型的 Bean 暴露，避免与业务模块的动态路由数据源冲突；
 * 同时保证 db-scheduler 的调度线程拥有独立连接（路由数据源依赖 ThreadLocal，调度线程中不可用）。</p>
 *
 * @author dqcer
 * @since 1.0.0
 */
@Slf4j
public class SchedulerDataSourceProvider implements AutoCloseable {

    private static final String DEFAULT_DRIVER_CLASS_NAME = "com.mysql.cj.jdbc.Driver";

    private final DataSource dataSource;

    public SchedulerDataSourceProvider(SchedulerProperties properties,
                                       ObjectProvider<SchedulerDataSourceResolver> resolverProvider) {
        SchedulerDataSourceResolver resolver = resolverProvider == null
                ? null : resolverProvider.getIfAvailable();
        if (resolver == null || !resolver.enabled()) {
            throw new IllegalStateException("[mcdull-scheduler] 未找到 SchedulerDataSourceResolver，"
                    + "请引入 system-starter 或由 system-core 注册本地实现");
        }

        String code = StringUtils.hasText(properties.getDatasourceCode())
                ? properties.getDatasourceCode()
                : SchedulerDataSourceResolver.PLATFORM_SCHEDULER_CODE;
        SchedulerRoutingDecision decision = resolver.resolve(code);
        if (decision == null || !StringUtils.hasText(decision.url())
                || !StringUtils.hasText(decision.username())) {
            throw new IllegalStateException("[mcdull-scheduler] 调度库连接描述符不完整: code=" + code);
        }

        this.dataSource = DataSourceBuilder.create()
                .url(decision.url())
                .username(decision.username())
                .password(decision.password())
                .driverClassName(StringUtils.hasText(decision.driverClassName())
                        ? decision.driverClassName() : DEFAULT_DRIVER_CLASS_NAME)
                .build();
        log.info("[mcdull-scheduler] 调度库连接由 SchedulerDataSourceResolver 提供: code={}", code);
    }

    public DataSource getDataSource() {
        return dataSource;
    }

    @Override
    public void close() {
        if (dataSource instanceof AutoCloseable closeable) {
            try {
                closeable.close();
            } catch (Exception e) {
                log.warn("[mcdull-scheduler] 关闭调度表库连接池失败: {}", e.getMessage());
            }
        }
    }
}
