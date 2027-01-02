package io.gitee.dqcer.mcdull.system.core.web.manager;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.gitee.dqcer.mcdull.common.enums.ApplicationCode;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.system.core.config.TenantInitProperties;
import io.gitee.dqcer.mcdull.system.core.model.entity.DatasourceEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.TenantEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.TenantInitTaskEntity;
import io.gitee.dqcer.mcdull.system.core.model.enums.TenantInitStatusEnum;
import io.gitee.dqcer.mcdull.system.core.model.enums.TenantInitStepEnum;
import io.gitee.dqcer.mcdull.system.core.model.enums.TenantIsolationModeEnum;
import io.gitee.dqcer.mcdull.system.core.model.vo.TenantInitProgressVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.TenantTaskVO;
import io.gitee.dqcer.mcdull.system.core.web.mapper.DatasourceMapper;
import io.gitee.dqcer.mcdull.system.core.web.mapper.TenantInitTaskMapper;
import io.gitee.dqcer.mcdull.system.core.web.mapper.TenantMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.DatasourceMetadataReader;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
public class TenantInitExecutor {

    @Resource
    private TenantMapper tenantMapper;
    @Resource
    private DatasourceMapper datasourceMapper;
    @Resource
    private DatasourceMetadataReader datasourceMetadataReader;
    @Resource
    private TenantInitTaskMapper taskMapper;
    @Resource
    private DatasourceCryptoManager cryptoManager;
    @Resource
    private TenantInitProperties properties;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    public TenantTaskVO start(Integer tenantId, Boolean force) {
        TenantEntity tenant = tenantMapper.selectById(tenantId);
        if (tenant == null || Boolean.TRUE.equals(tenant.getDelFlag())) {
            throw new BusinessException("system.tenant.not.exist");
        }
        if (!TenantInitStatusEnum.SUCCESS.getCode().equals(tenant.getInitStatus()) && Boolean.TRUE.equals(force)) {
            throw new BusinessException("system.tenant.init.force.invalid");
        }
        LambdaQueryWrapper<TenantInitTaskEntity> query = new LambdaQueryWrapper<>();
        query.eq(TenantInitTaskEntity::getTenantId, tenantId)
             .eq(TenantInitTaskEntity::getStatus, 0)
             .eq(TenantInitTaskEntity::getDelFlag, false);
        List<TenantInitTaskEntity> runningTasks = taskMapper.selectList(query);
        if (!runningTasks.isEmpty()) {
            Date staleBefore = new Date(System.currentTimeMillis() - properties.getTaskTtlSeconds() * 1000);
            boolean hasActive = false;
            for (TenantInitTaskEntity running : runningTasks) {
                Date started = running.getStartedTime();
                if (started != null && started.before(staleBefore)) {
                    log.warn("recycle stale tenant init task, taskNo={}", running.getTaskNo());
                    recycleStaleTask(running);
                } else {
                    hasActive = true;
                }
            }
            if (hasActive) {
                throw new BusinessException("system.tenant.init.running");
            }
        }

        String taskNo = "init-" + tenantId + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        boolean rowMode = TenantIsolationModeEnum.ROW.getCode().equals(tenant.getIsolationMode());
        String databaseName;
        if (rowMode) {
            DatasourceEntity shared = datasourceMetadataReader.getShared();
            if (shared == null) {
                throw new BusinessException("system.tenant.shared.datasource.missing");
            }
            databaseName = databaseNameOf(shared.getJdbcUrl());
        } else {
            databaseName = "tenant_" + tenantId;
        }
        TenantInitTaskEntity task = new TenantInitTaskEntity();
        task.setTaskNo(taskNo);
        task.setTenantId(tenantId);
        task.setDatasourceId(tenant.getDatasourceId());
        task.setDatabaseName(databaseName);
        task.setStatus(0);
        task.setProgress(0);
        task.setCurrentStepCode(TenantInitStepEnum.DB_EXISTS_CHECK.getCode());
        task.setDatabaseCreated(false);
        task.setForceFlag(Boolean.TRUE.equals(force));
        task.setApplicationCodes(tenant.getApplicationCode());
        task.setScriptStatuses("{}");
        task.setStepLogs("[]");
        task.setStartedTime(new Date());
        taskMapper.insert(task);

        TenantEntity updating = new TenantEntity();
        updating.setId(tenantId);
        updating.setInitStatus(TenantInitStatusEnum.RUNNING.getCode());
        tenantMapper.updateById(updating);

        TenantTaskVO result = new TenantTaskVO();
        result.setTaskNo(taskNo);
        result.setTenantId(tenantId);
        result.setDatabaseName(databaseName);
        result.setInitStatus(TenantInitStatusEnum.RUNNING.getCode());
        result.setCurrentStepCode(TenantInitStepEnum.DB_EXISTS_CHECK.getCode());
        // 直接传入已插入的任务对象并使用项目线程池，避免异步线程重新查库、以及依赖 ForkJoinPool.commonPool
        CompletableFuture.runAsync(() -> execute(task), threadPoolTaskExecutor);
        return result;
    }

    public TenantInitProgressVO snapshot(String taskNo) {
        TenantInitTaskEntity task = findTask(taskNo);
        TenantInitProgressVO vo = new TenantInitProgressVO();
        vo.setTenantId(task.getTenantId());
        vo.setTaskNo(taskNo);
        vo.setTaskId(taskNo);
        vo.setStepCode(task.getCurrentStepCode());
        vo.setStepName(stepName(task.getCurrentStepCode()));
        vo.setProgress(task.getProgress());
        vo.setStatus(task.getStatus());
        vo.setErrorCode(task.getErrorCode());
        vo.setErrorMessage(task.getErrorMessage());
        vo.setStepLogs(parseStepLogs(task.getStepLogs()));
        vo.setDatabaseName(task.getDatabaseName());
        vo.setDatabaseCreated(task.getDatabaseCreated());
        vo.setTimestamp(System.currentTimeMillis());
        return vo;
    }

    private List<String> parseStepLogs(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            List<String> logs = JSON.parseArray(json, String.class);
            return logs == null ? new ArrayList<>() : logs;
        } catch (Exception e) {
            log.warn("parse step logs failed: {}", json, e);
            return new ArrayList<>();
        }
    }

    private void appendStepLog(TenantInitTaskEntity task, String message) {
        if (message == null || message.isBlank()) {
            return;
        }
        List<String> logs = parseStepLogs(task.getStepLogs());
        logs.add(message);
        task.setStepLogs(JSON.toJSONString(logs));
    }

    private void execute(TenantInitTaskEntity task) {
        String taskNo = task.getTaskNo();
        log.info("tenant init task start, taskNo={}, tenantId={}", taskNo, task.getTenantId());
        String stepCode = task.getCurrentStepCode() == null
                ? TenantInitStepEnum.DB_EXISTS_CHECK.getCode() : task.getCurrentStepCode();
        try {
            TenantEntity tenant = tenantMapper.selectById(task.getTenantId());
            boolean rowMode = tenant != null && TenantIsolationModeEnum.ROW.getCode().equals(tenant.getIsolationMode());
            DatasourceEntity datasource = rowMode
                    ? datasourceMetadataReader.getShared()
                    : datasourceMapper.selectById(task.getDatasourceId());
            if (tenant == null || datasource == null) {
                fail(task, stepCode, "system.tenant.not.exist");
                return;
            }
            String password = cryptoManager.decrypt(datasource.getPasswordCipher());
            String serverUrl = serverUrl(datasource.getJdbcUrl());

            boolean exists = true;
            if (rowMode) {
                // 共享库由运维预置（is_shared=1），不建 tenant_{id} 独立库；仅按 sys_sql_log 台账幂等播种一次
                progress(task, TenantInitStepEnum.DB_EXISTS_CHECK, 15, "共享库行隔离，跳过独立库创建");
            } else {
                progress(task, TenantInitStepEnum.DB_EXISTS_CHECK, 10, "预检目标库 " + task.getDatabaseName());
                exists = databaseExists(serverUrl, datasource.getUsername(), password, task.getDatabaseName());
                // 非 force 且目标库已存在时，仅当该库不是本租户已初始化的库（如未知同名库）才拒绝；
                // 已归属本租户的库允许继续，按 sys_sql_log 台账增量补齐新开通应用的脚本。
                // 注意：start() 已在异步执行前把 initStatus 置为 RUNNING，故不能用 initStatus == SUCCESS
                // 判断归属；tenant.database_name 仅在初始化成功后写回，与 task.databaseName 相等即表明库已归属本租户。
                boolean ownedByTenant = task.getDatabaseName().equals(tenant.getDatabaseName());
                if (exists && !ownedByTenant && !Boolean.TRUE.equals(task.getDatabaseCreated())
                        && !Boolean.TRUE.equals(task.getForceFlag())) {
                    fail(task, stepCode, "system.tenant.database.exists");
                    return;
                }
                progress(task, TenantInitStepEnum.DB_EXISTS_CHECK, 15, exists ? "目标库已存在，跳过建库" : "目标库不存在，预检通过");

                if (!exists) {
                    progress(task, TenantInitStepEnum.CREATE_DATABASE, 30, "创建数据库 " + task.getDatabaseName());
                    createDatabase(serverUrl, datasource.getUsername(), password, task.getDatabaseName());
                    task.setDatabaseCreated(true);
                    updateTask(task);
                    progress(task, TenantInitStepEnum.CREATE_DATABASE, 35, "CREATE DATABASE 完成");
                }
            }

            Set<String> appliedApps = exists
                    ? appliedApps(datasource.getJdbcUrl(), datasource.getUsername(), password, task.getDatabaseName())
                    : new HashSet<>();
            List<String> apps = JSON.parseArray(task.getApplicationCodes(), String.class);
            Map<String, String> scriptStatuses = new HashMap<>();
            if (apps != null) {
                int index = 0;
                for (String app : apps) {
                    index++;
                    int percent = 35 + (50 / Math.max(apps.size(), 1)) * index;
                    // 系统设置（system）表结构位于平台库（administrator 全量脚本），租户库无需初始化脚本
                    if (ApplicationCode.SYSTEM.getCode().equals(app)) {
                        log.info("skip platform init script app={}, database={}", app, task.getDatabaseName());
                        scriptStatuses.put(app, "skipped");
                        task.setScriptStatuses(JSON.toJSONString(scriptStatuses));
                        updateTask(task);
                        continue;
                    }
                    // 已按台账执行过的应用跳过，避免重复建表；
                    // 未执行的应用（如新开通的 ticket）必须执行脚本，缺失即失败，禁止静默跳过
                    if (appliedApps.contains(app)) {
                        log.info("skip applied init script app={}, database={}", app, task.getDatabaseName());
                        scriptStatuses.put(app, "skipped");
                        task.setScriptStatuses(JSON.toJSONString(scriptStatuses));
                        updateTask(task);
                        continue;
                    }
                    progress(task, TenantInitStepEnum.APP_SCRIPT, percent, "执行 " + app + " 初始化脚本");
                    executeScript(datasource.getJdbcUrl(), datasource.getUsername(), password, task.getDatabaseName(), app);
                    scriptStatuses.put(app, "success");
                    task.setScriptStatuses(JSON.toJSONString(scriptStatuses));
                    updateTask(task);
                }
            }

            TenantEntity updating = new TenantEntity();
            updating.setId(task.getTenantId());
            updating.setDatabaseName(task.getDatabaseName());
            updating.setInitStatus(TenantInitStatusEnum.SUCCESS.getCode());
            tenantMapper.updateById(updating);

            task.setStatus(1);
            task.setProgress(100);
            task.setFinishedTime(new Date());
            task.setCurrentStepCode(TenantInitStepEnum.DONE.getCode());
            updateTask(task);
            progress(task, TenantInitStepEnum.DONE, 100, "初始化成功");
        } catch (Exception e) {
            log.error("tenant init task failed, taskNo={}", taskNo, e);
            String errorCode = e instanceof BusinessException && "system.tenant.init.script.missing".equals(e.getMessage())
                    ? "system.tenant.init.script.missing" : "system.tenant.init.failed";
            try {
                fail(task, stepCode, errorCode);
            } catch (Exception failEx) {
                log.error("mark tenant init task failed, taskNo={}", taskNo, failEx);
            }
        }
    }

    /**
     * 从目标库 sys_sql_log 台账读取已执行过的应用脚本编码集合。
     * 台账表不存在时返回空集合，由调用方按全量脚本执行。
     */
    private Set<String> appliedApps(String jdbcUrl, String username, String password, String databaseName) {
        Set<String> applied = new HashSet<>();
        try (Connection connection = DriverManager.getConnection(jdbcUrl, username, password);
             Statement statement = connection.createStatement()) {
            statement.execute("USE `" + databaseName + "`");
            try (ResultSet rs = statement.executeQuery(
                    "SELECT DISTINCT `system` FROM `sys_sql_log`")) {
                while (rs.next()) {
                    String system = rs.getString(1);
                    if (system != null && !system.isBlank()) {
                        applied.add(system);
                    }
                }
            }
        } catch (Exception e) {
            log.info("read sys_sql_log for database={} skipped: {}", databaseName, e.getMessage());
        }
        return applied;
    }

    private void executeScript(String jdbcUrl, String username, String password, String databaseName, String app) throws Exception {
        Path appDir = Paths.get(properties.getInitScriptDir(), app);
        Path script = null;
        if (Files.isDirectory(appDir)) {
            try (var stream = Files.list(appDir)) {
                script = stream.filter(Files::isRegularFile)
                        .filter(p -> p.getFileName().toString().endsWith(".full.sql"))
                        .findFirst().orElse(null);
            }
        }
        if (script == null) {
            throw new BusinessException("system.tenant.init.script.missing");
        }
        log.info("apply init script app={}, script={}, database={}", app, script, databaseName);
        String content = Files.readString(script, StandardCharsets.UTF_8);
        try (Connection connection = DriverManager.getConnection(jdbcUrl, username, password);
             Statement statement = connection.createStatement()) {
            statement.execute("USE `" + databaseName + "`");
            for (String sql : splitSqlStatements(content)) {
                if (!sql.isEmpty()) {
                    statement.execute(sql);
                }
            }
        }
    }

    /**
     * 按分号拆分 SQL，但忽略单引号/双引号/反引号内以及 "--" 行注释中的分号。
     */
    private List<String> splitSqlStatements(String content) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        char quote = 0;
        boolean lineComment = false;
        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            char next = i + 1 < content.length() ? content.charAt(i + 1) : 0;
            if (lineComment) {
                if (c == '\n' || c == '\r') {
                    lineComment = false;
                    current.append(' ');
                }
                continue;
            }
            if (quote != 0) {
                current.append(c);
                if (c == '\\' && quote != '`' && i + 1 < content.length()) {
                    current.append(next);
                    i++;
                } else if (c == quote) {
                    if (next == quote) {
                        current.append(next);
                        i++;
                    } else {
                        quote = 0;
                    }
                }
                continue;
            }
            if (c == '-' && next == '-') {
                lineComment = true;
                i++;
                continue;
            }
            if (c == '#' ) {
                lineComment = true;
                continue;
            }
            if (c == '\'' || c == '"' || c == '`') {
                quote = c;
                current.append(c);
                continue;
            }
            if (c == ';') {
                String sql = current.toString().trim();
                if (!sql.isEmpty()) {
                    statements.add(sql);
                }
                current.setLength(0);
                continue;
            }
            current.append(c);
        }
        String tail = current.toString().trim();
        if (!tail.isEmpty()) {
            statements.add(tail);
        }
        return statements;
    }

    private boolean databaseExists(String serverUrl, String username, String password, String databaseName) throws Exception {
        try (Connection connection = DriverManager.getConnection(serverUrl, username, password);
             PreparedStatement ps = connection.prepareStatement(
                     "SELECT SCHEMA_NAME FROM INFORMATION_SCHEMA.SCHEMATA WHERE SCHEMA_NAME = ?")) {
            ps.setString(1, databaseName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void createDatabase(String serverUrl, String username, String password, String databaseName) throws Exception {
        try (Connection connection = DriverManager.getConnection(serverUrl, username, password);
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + databaseName + "`");
        }
    }

    private String serverUrl(String jdbcUrl) {
        String base = jdbcUrl;
        String query = "";
        int q = base.indexOf('?');
        if (q > 0) {
            query = base.substring(q);
            base = base.substring(0, q);
        }
        int slash = base.lastIndexOf('/');
        if (slash > "jdbc:mysql://".length()) {
            base = base.substring(0, slash);
        }
        return base + query;
    }

    /** 从 jdbcUrl 提取库名，用于 ROW 共享库初始化脚本的 USE 目标 */
    private String databaseNameOf(String jdbcUrl) {
        String base = jdbcUrl;
        int q = base.indexOf('?');
        if (q > 0) {
            base = base.substring(0, q);
        }
        int slash = base.lastIndexOf('/');
        return slash >= 0 && slash + 1 < base.length() ? base.substring(slash + 1) : "";
    }

    private TenantInitTaskEntity findTask(String taskNo) {
        LambdaQueryWrapper<TenantInitTaskEntity> query = new LambdaQueryWrapper<>();
        query.eq(TenantInitTaskEntity::getTaskNo, taskNo);
        TenantInitTaskEntity task = taskMapper.selectOne(query);
        if (task == null) {
            throw new BusinessException("system.tenant.init.task.not.exist");
        }
        return task;
    }

    private void updateTask(TenantInitTaskEntity task) {
        taskMapper.updateById(task);
    }

    private TenantInitProgressVO progress(TenantInitTaskEntity task, TenantInitStepEnum step, int percent, String message) {
        task.setCurrentStepCode(step.getCode());
        task.setProgress(percent);
        appendStepLog(task, message);
        updateTask(task);
        TenantInitProgressVO vo = new TenantInitProgressVO();
        vo.setTenantId(task.getTenantId());
        vo.setTaskNo(task.getTaskNo());
        vo.setTaskId(task.getTaskNo());
        vo.setStepCode(step.getCode());
        vo.setStepName(step.getText());
        vo.setProgress(percent);
        vo.setMessage(message);
        vo.setDatabaseName(task.getDatabaseName());
        vo.setDatabaseCreated(task.getDatabaseCreated());
        vo.setTimestamp(System.currentTimeMillis());
        return vo;
    }

    private void fail(TenantInitTaskEntity task, String stepCode, String errorCode) {
        task.setStatus(2);
        task.setErrorCode(errorCode);
        task.setErrorMessage(errorCode);
        task.setFinishedTime(new Date());
        appendStepLog(task, errorCode);
        updateTask(task);
        TenantEntity updating = new TenantEntity();
        updating.setId(task.getTenantId());
        updating.setInitStatus(TenantInitStatusEnum.FAILED.getCode());
        tenantMapper.updateById(updating);
    }

    private void recycleStaleTask(TenantInitTaskEntity task) {
        task.setStatus(2);
        task.setErrorCode("system.tenant.init.failed");
        task.setErrorMessage("system.tenant.init.failed");
        task.setFinishedTime(new Date());
        appendStepLog(task, "system.tenant.init.failed");
        updateTask(task);
    }

    private String stepName(String code) {
        return TenantInitStepEnum.DONE.getCode().equals(code) ? TenantInitStepEnum.DONE.getText()
                : TenantInitStepEnum.DB_EXISTS_CHECK.getCode().equals(code) ? TenantInitStepEnum.DB_EXISTS_CHECK.getText()
                : TenantInitStepEnum.CREATE_DATABASE.getCode().equals(code) ? TenantInitStepEnum.CREATE_DATABASE.getText()
                : TenantInitStepEnum.APP_SCRIPT.getCode().equals(code) ? TenantInitStepEnum.APP_SCRIPT.getText()
                : TenantInitStepEnum.WRITE_BACK.getCode().equals(code) ? TenantInitStepEnum.WRITE_BACK.getText()
                : "初始化";
    }
}
