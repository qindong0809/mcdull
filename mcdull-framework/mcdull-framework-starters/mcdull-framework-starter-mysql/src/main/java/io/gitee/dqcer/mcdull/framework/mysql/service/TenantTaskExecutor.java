package io.gitee.dqcer.mcdull.framework.mysql.service;

import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantContext;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantIsolationMode;
import io.gitee.dqcer.mcdull.framework.mysql.Database;
import io.gitee.dqcer.mcdull.framework.mysql.config.DataSourceBuilder;
import io.gitee.dqcer.mcdull.framework.mysql.config.DynamicContextHolder;
import io.gitee.dqcer.mcdull.framework.mysql.properties.DataSourceProperties;
import io.gitee.dqcer.mcdull.framework.mysql.routing.SwitchableDataSource;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantDataSourceResolver;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantTaskExecutorPort;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantTaskResult;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantRoutingDecision;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Map;
import java.util.function.IntConsumer;

/**
 * 租户批量任务执行器：后台任务场景下受控切库的统一入口。
 *
 * <p>请求侧的唯一切库点是 {@code DynamicDatasourceInterceptor}；本执行器是后台任务侧的唯一入口，
 * 负责租户数据源解析、池注册、上下文压栈/出栈与单租户异常隔离。
 * 业务只提供"在某个租户库里做什么"（{@link IntConsumer}），不接触切库细节。</p>
 *
 * <p>框架层不认识租户列表来源与应用编码语义：调用方负责传入 tenantId 列表并自行过滤。</p>
 *
 * @author dqcer
 */
public class TenantTaskExecutor implements TenantTaskExecutorPort {

    private static final Logger log = LoggerFactory.getLogger(TenantTaskExecutor.class);

    /** MySQL ER_NO_SUCH_TABLE：表不存在 */
    private static final int ER_NO_SUCH_TABLE = 1146;

    /** JDBC SQLState：base table or view not found */
    private static final String SQL_STATE_TABLE_NOT_FOUND = "42S02";

    private final ObjectProvider<TenantDataSourceResolver> resolverProvider;

    private final SwitchableDataSource switchableDataSource;

    private final DataSourceProperties dataSourceProperties;

    public TenantTaskExecutor(ObjectProvider<TenantDataSourceResolver> resolverProvider,
                              SwitchableDataSource switchableDataSource,
                              DataSourceProperties dataSourceProperties) {
        this.resolverProvider = resolverProvider;
        this.switchableDataSource = switchableDataSource;
        this.dataSourceProperties = dataSourceProperties;
    }

    /**
     * 在每个开通该应用的租户库上下文中执行一次 action，单租户失败不影响其余租户。
     *
     * <p>租户发现、appCode 过滤、数据源解析由 resolver 一次完成；调用方只提供应用编码与动作。</p>
     *
     * @param applicationCode 调用方应用编码（如 workflow），为空表示不过滤
     * @param action          在租户库上下文中执行的动作，入参为 tenantId
     * @return 成功/失败汇总
     */
    @Override
    public TenantTaskResult execute(String applicationCode, IntConsumer action) {
        TenantDataSourceResolver resolver = resolverProvider.orderedStream().findFirst().orElse(TenantDataSourceResolver.NOOP);
        if (!resolver.enabled()) {
            LogHelp.info(log, "tenant task skipped: tenant routing disabled");
            return new TenantTaskResult(0, 0);
        }

        Map<Integer, TenantRoutingDecision> decisions;
        try {
            decisions = resolver.resolveForTasks(applicationCode);
        } catch (RuntimeException ex) {
            LogHelp.error(log, "resolve tenant data sources failed, skip this round. app={}, cause={}",
                    applicationCode, ex.getMessage(), ex);
            return new TenantTaskResult(0, 0);
        }
        if (decisions == null || decisions.isEmpty()) {
            return new TenantTaskResult(0, 0);
        }

        int succeeded = 0;
        int failed = 0;
        for (Map.Entry<Integer, TenantRoutingDecision> entry : decisions.entrySet()) {
            Integer tenantId = entry.getKey();
            TenantRoutingDecision decision = entry.getValue();
            if (decision == null || !decision.authorized() || decision.dataSource() == null) {
                LogHelp.warn(log, "tenant task skipped, no available datasource. tenantId={}", tenantId);
                failed++;
                continue;
            }
            if (runOne(decision, tenantId, action)) {
                succeeded++;
            } else {
                failed++;
            }
        }
        return new TenantTaskResult(succeeded, failed);
    }

    private boolean runOne(TenantRoutingDecision decision, Integer tenantId, IntConsumer action) {
        TenantRoutingDecision.DataSource ds = decision.dataSource();
        ensureDataSource(ds);

        String pushedKey = null;
        try {
            DynamicContextHolder.push(ds.key());
            pushedKey = ds.key();
            // 后台任务线程绑定租户上下文，供行级注入使用；withTenant 保证 finally 恢复原上下文
            TenantIsolationMode isolationMode = TenantIsolationMode.ofCode(decision.isolationMode());
            TenantContext.withTenant(String.valueOf(tenantId), isolationMode, () -> action.accept(tenantId));
            return true;
        } catch (RuntimeException ex) {
            if (isTableMissing(ex)) {
                // 表缺失属于租户库 schema 未就绪/被删，跳过本租户；不重试、不上报，由 error 日志暴露
                LogHelp.error(log, "tenant task skipped: table missing in tenant schema. tenantId={}, cause={}",
                        tenantId, ex.getMessage());
            } else {
                LogHelp.error(log, "tenant task failed. tenantId={}, cause={}", tenantId, ex.getMessage());
            }
            return false;
        } finally {
            if (pushedKey != null) {
                String peek = DynamicContextHolder.peek();
                if (pushedKey.equals(peek)) {
                    DynamicContextHolder.poll();
                } else {
                    LogHelp.error(log, "tenant routing stack corrupted. expected={}, actual={}", pushedKey, peek);
                    DynamicContextHolder.clear();
                }
            }
        }
    }

    /**
     * 沿异常链识别 MySQL 表不存在错误。MyBatis/Druid 会包装 SQLException，故需遍历 cause 链。
     */
    private static boolean isTableMissing(Throwable ex) {
        Throwable cursor = ex;
        while (cursor != null) {
            if (cursor instanceof java.sql.SQLException sqlEx) {
                if (sqlEx.getErrorCode() == ER_NO_SUCH_TABLE
                        || SQL_STATE_TABLE_NOT_FOUND.equals(sqlEx.getSQLState())) {
                    return true;
                }
            }
            if (cursor.getCause() == cursor) {
                break;
            }
            cursor = cursor.getCause();
        }
        return false;
    }

    private void ensureDataSource(TenantRoutingDecision.DataSource ds) {
        if (switchableDataSource.containsDataSource(ds.key())) {
            return;
        }
        Database database = new Database();
        database.setUrl(ds.url());
        database.setUsername(ds.username());
        database.setPassword(ds.password());
        switchableDataSource.addDataSource(ds.key(), DataSourceBuilder.convertDruid(dataSourceProperties, database));
    }
}
