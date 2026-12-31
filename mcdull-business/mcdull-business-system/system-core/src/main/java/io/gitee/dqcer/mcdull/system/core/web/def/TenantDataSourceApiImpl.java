package io.gitee.dqcer.mcdull.system.core.web.def;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.framework.base.wrapper.TenantCode;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantRoutingDecision;
import io.gitee.dqcer.mcdull.system.api.service.TenantDataSourceApi;
import io.gitee.dqcer.mcdull.system.api.util.Base32Codec;
import io.gitee.dqcer.mcdull.system.api.vo.RemoteDataSourceKeyVO;
import io.gitee.dqcer.mcdull.system.api.vo.EnabledTenantVO;
import io.gitee.dqcer.mcdull.system.api.vo.RemoteTenantDataSourceInfoVO;
import io.gitee.dqcer.mcdull.system.api.vo.TenantRoutingDecisionVO;
import io.gitee.dqcer.mcdull.system.api.vo.TenantTaskDataSourceVO;
import io.gitee.dqcer.mcdull.system.core.model.entity.DatasourceEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.TenantEntity;
import io.gitee.dqcer.mcdull.system.core.model.enums.TenantInitStatusEnum;
import io.gitee.dqcer.mcdull.system.core.model.enums.TenantIsolationModeEnum;
import io.gitee.dqcer.mcdull.system.core.web.service.DatasourceMetadataReader;
import io.gitee.dqcer.mcdull.system.core.web.service.ITenantAuthService;
import io.gitee.dqcer.mcdull.system.core.web.service.ITenantService;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 租户数据源内部接口实现。
 *
 * @author dqcer
 */
@Primary
@RestController
public class TenantDataSourceApiImpl implements TenantDataSourceApi {

    private static final String DEFAULT_KEY_VERSION = "v1";

    @Resource
    private ITenantService tenantService;
    @Resource
    private DatasourceMetadataReader datasourceMetadataReader;
    @Resource
    private ITenantAuthService tenantAuthService;

    @Value("${MCDULL_DATASOURCE_AES_KEY:}")
    private String configuredKey;

    @Value("${MCDULL_DATASOURCE_AES_VERSION:v1}")
    private String keyVersion;

    @Override
    public InnerResult<RemoteDataSourceKeyVO> getDataSourceKey() {
        if (configuredKey == null || configuredKey.getBytes(StandardCharsets.UTF_8).length != 32) {
            return InnerResult.error("MCDULL_DATASOURCE_AES_KEY is missing or invalid; expected 32 bytes");
        }
        RemoteDataSourceKeyVO vo = new RemoteDataSourceKeyVO();
        vo.setKey(Base32Codec.encode(configuredKey.getBytes(StandardCharsets.UTF_8)));
        vo.setKeyVersion(keyVersion == null || keyVersion.isBlank() ? DEFAULT_KEY_VERSION : keyVersion);
        return InnerResult.success(vo);
    }

    @Override
    public InnerResult<TenantRoutingDecisionVO> getDataSourceRouting(String userId,
                                                               Integer tenantId,
                                                               Boolean administratorFlag) {
        if (tenantId == null || tenantId <= 0) {
            return InnerResult.error(TenantCode.TENANT_FORBIDDEN);
        }

        // 管理员标识不再豁免租户授权：所有用户必须命中 platform_tenant_user 关联才允许路由到目标租户库
        if (userId == null || userId.isBlank()) {
            return InnerResult.error(TenantCode.TENANT_FORBIDDEN);
        }
        try {
            Set<Integer> authorized = tenantAuthService.authorizedTenantIds(Integer.valueOf(userId));
            if (authorized == null || !authorized.contains(tenantId)) {
                return InnerResult.error(TenantCode.TENANT_FORBIDDEN);
            }
        } catch (NumberFormatException ex) {
            return InnerResult.error(TenantCode.TENANT_FORBIDDEN);
        }

        InnerResult<RemoteTenantDataSourceInfoVO> dsResult = buildTenantDataSource(tenantId);
        if (!dsResult.isOk()) {
            return InnerResult.error(dsResult.getCode(), dsResult.getMessage());
        }

        RemoteTenantDataSourceInfoVO source = dsResult.unwrap();
        TenantRoutingDecisionVO decision = new TenantRoutingDecisionVO();
        decision.setAuthorized(true);
        decision.setDataSource(source);
        decision.setIsolationMode(source.getIsolationMode());
        return InnerResult.success(decision);
    }

    @Override
    public InnerResult<List<TenantTaskDataSourceVO>> getDataSourceForTasks(String applicationCode) {
        List<TenantTaskDataSourceVO> result = new ArrayList<>();
        // system 侧一次完成租户发现 + appCode 过滤 + 数据源解析
        for (EnabledTenantVO tenant : tenantService.listEnabled()) {
            if (applicationCode != null && !applicationCode.isBlank()
                    && (tenant.getApplicationCode() == null || !tenant.getApplicationCode().contains(applicationCode))) {
                continue;
            }
            InnerResult<RemoteTenantDataSourceInfoVO> dsResult = buildTenantDataSource(tenant.getTenantId());
            if (!dsResult.isOk()) {
                continue;
            }
            RemoteTenantDataSourceInfoVO source = dsResult.unwrap();
            TenantTaskDataSourceVO vo = new TenantTaskDataSourceVO();
            vo.setTenantId(source.getTenantId());
            vo.setKey(source.getKey());
            vo.setUrl(source.getUrl());
            vo.setUsername(source.getUsername());
            vo.setPassword(source.getPassword());
            vo.setIsolationMode(source.getIsolationMode());
            result.add(vo);
        }
        return InnerResult.success(result);
    }

    @Override
    public InnerResult<TenantRoutingDecisionVO> getDataSourceForInternal(Integer tenantId) {
        if (tenantId == null || tenantId <= 0) {
            return InnerResult.error(TenantCode.TENANT_FORBIDDEN);
        }
        InnerResult<RemoteTenantDataSourceInfoVO> dsResult = buildTenantDataSource(tenantId);
        if (!dsResult.isOk()) {
            return InnerResult.error(dsResult.getCode(), dsResult.getMessage());
        }
        RemoteTenantDataSourceInfoVO source = dsResult.unwrap();
        TenantRoutingDecisionVO decision = new TenantRoutingDecisionVO();
        decision.setAuthorized(true);
        decision.setDataSource(source);
        decision.setIsolationMode(source.getIsolationMode());
        return InnerResult.success(decision);
    }

    private InnerResult<RemoteTenantDataSourceInfoVO> buildTenantDataSource(Integer tenantId) {
        TenantEntity tenant = tenantService.getEntity(tenantId);
        if (tenant == null || Boolean.TRUE.equals(tenant.getDelFlag()) || Boolean.TRUE.equals(tenant.getInactive())
                || !TenantInitStatusEnum.SUCCESS.getCode().equals(tenant.getInitStatus())
                || (tenant.getExpireTime() != null && tenant.getExpireTime().before(new Date()))) {
            return InnerResult.error(TenantCode.TENANT_FORBIDDEN);
        }
        Integer isolationMode = tenant.getIsolationMode() == null
                ? TenantIsolationModeEnum.DATABASE.getCode() : tenant.getIsolationMode();
        boolean rowMode = TenantIsolationModeEnum.ROW.getCode().equals(isolationMode);
        // ROW 模式所有租户共用一条 is_shared=1 的共享库；DATABASE 模式按 tenant 绑定独立数据源
        DatasourceEntity datasource = rowMode
                ? datasourceMetadataReader.getShared()
                : datasourceMetadataReader.getById(tenant.getDatasourceId());
        if (datasource == null || Boolean.TRUE.equals(datasource.getDelFlag()) || Boolean.TRUE.equals(datasource.getInactive())) {
            return InnerResult.error(TenantCode.DATASOURCE_FORBIDDEN);
        }

        RemoteTenantDataSourceInfoVO vo = new RemoteTenantDataSourceInfoVO();
        vo.setTenantId(tenantId);
        vo.setIsolationMode(isolationMode);
        if (rowMode) {
            // 共享库 lookupKey 固定，url 直接取共享库 jdbcUrl（不替换库名）
            vo.setKey(TenantRoutingDecision.ROW_SHARED_KEY);
            vo.setUrl(datasource.getJdbcUrl());
        } else {
            String databaseName = tenant.getDatabaseName() == null || tenant.getDatabaseName().isBlank()
                    ? "tenant_" + tenantId
                    : tenant.getDatabaseName();
            vo.setKey("tenant_" + tenantId);
            vo.setUrl(tenantUrl(datasource.getJdbcUrl(), databaseName));
        }
        vo.setUsername(datasource.getUsername());
        // 只返回密文：缓存 VO 不得含明文，由 resolver 使用时解密
        vo.setPassword(datasource.getPasswordCipher());
        return InnerResult.success(vo);
    }

    private String tenantUrl(String jdbcUrl, String databaseName) {
        if (jdbcUrl == null || jdbcUrl.isBlank()) {
            return jdbcUrl;
        }
        String query = "";
        String base = jdbcUrl;
        int q = base.indexOf('?');
        if (q > 0) {
            query = base.substring(q);
            base = base.substring(0, q);
        }
        int scheme = base.indexOf("//");
        int slash = scheme < 0 ? -1 : base.indexOf('/', scheme + 2);
        if (slash < 0) {
            return base + "/" + databaseName + query;
        }
        return base.substring(0, slash + 1) + databaseName + query;
    }
}
