package io.gitee.dqcer.mcdull.system.core.web.manager;

import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.system.core.model.dto.TenantAdminAddDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.DatasourceEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.TenantEntity;
import io.gitee.dqcer.mcdull.system.core.model.enums.TenantInitStatusEnum;
import io.gitee.dqcer.mcdull.system.core.web.mapper.DatasourceMapper;
import io.gitee.dqcer.mcdull.system.core.web.mapper.TenantMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Date;

/**
 * 平台侧直连目标租户库创建管理员账号。
 *
 * <p>平台管理员界面操作的是平台库，而 sys_user 位于各租户库 tenant_{id}，
 * 因此本管理器按 tenantId 解析数据源并直连目标租户库插入 administrator_flag=1 的用户。
 * 与租户初始化解耦，属于平台侧独立入口；不参与平台库事务，也不共享租户实体。</p>
 *
 * @author dqcer
 */
@Slf4j
@Component
public class TenantAdminManager {

    private static final int DEFAULT_DEPARTMENT_ID = 1;

    @Resource
    private TenantMapper tenantMapper;
    @Resource
    private DatasourceMapper datasourceMapper;
    @Resource
    private DatasourceCryptoManager cryptoManager;
    @Resource
    private IPasswordManager passwordManager;

    public Integer createAdmin(TenantAdminAddDTO dto) {
        TenantEntity tenant = tenantMapper.selectById(dto.getTenantId());
        if (tenant == null || Boolean.TRUE.equals(tenant.getDelFlag())) {
            throw new BusinessException("system.tenant.not.exist");
        }
        if (!TenantInitStatusEnum.SUCCESS.getCode().equals(tenant.getInitStatus())) {
            throw new BusinessException("system.tenant.init.force.invalid");
        }
        String databaseName = tenant.getDatabaseName();
        if (databaseName == null || databaseName.isBlank()) {
            throw new BusinessException("system.tenant.not.exist");
        }
        DatasourceEntity datasource = datasourceMapper.selectById(tenant.getDatasourceId());
        if (datasource == null) {
            throw new BusinessException("system.tenant.not.exist");
        }
        String password = cryptoManager.decrypt(datasource.getPasswordCipher());
        String encodedPwd = passwordManager.encodeFromWeb(dto.getPassword());
        String loginName = dto.getLoginName().trim();
        String now = new Timestamp(new Date().getTime()).toString();
        try (Connection connection = DriverManager.getConnection(datasource.getJdbcUrl(), datasource.getUsername(), password)) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("USE `" + databaseName + "`");
            }
            if (existsLoginName(connection, loginName)) {
                throw new BusinessException("system.user.account.exists");
            }
            return insertAdmin(connection, loginName, encodedPwd, dto, now);
        } catch (SQLException e) {
            log.error("create tenant admin failed, tenantId={}, loginName={}", dto.getTenantId(), loginName, e);
            throw new BusinessException("system.tenant.admin.create.failed");
        }
    }

    private boolean existsLoginName(Connection connection, String loginName) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT id FROM sys_user WHERE login_name_key = ? LIMIT 1")) {
            ps.setString(1, loginName.toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Integer insertAdmin(Connection connection, String loginName, String encodedPwd,
                                TenantAdminAddDTO dto, String now) throws SQLException {
        String sql = "INSERT INTO sys_user (login_name, login_pwd, actual_name, email, gender, phone, "
                + "department_id, administrator_flag, created_by, created_time, updated_by, updated_time, inactive, del_flag) "
                + "VALUES (?, ?, ?, ?, 0, ?, ?, 1, 0, ?, null, null, 0, 0)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, loginName);
            ps.setString(2, encodedPwd);
            ps.setString(3, dto.getActualName().trim());
            ps.setString(4, dto.getEmail() == null ? "" : dto.getEmail().trim());
            ps.setString(5, dto.getPhone() == null ? "" : dto.getPhone().trim());
            ps.setInt(6, DEFAULT_DEPARTMENT_ID);
            ps.setString(7, now);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("insert sys_user returned no generated key");
    }
}
