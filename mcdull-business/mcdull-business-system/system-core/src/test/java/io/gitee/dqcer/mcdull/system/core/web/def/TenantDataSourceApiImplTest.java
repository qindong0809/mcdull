package io.gitee.dqcer.mcdull.system.core.web.def;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.framework.base.wrapper.TenantCode;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantRoutingDecision;
import io.gitee.dqcer.mcdull.system.api.util.Base32Codec;
import io.gitee.dqcer.mcdull.system.api.vo.RemoteDataSourceKeyVO;
import io.gitee.dqcer.mcdull.system.api.vo.RemoteTenantDataSourceInfoVO;
import io.gitee.dqcer.mcdull.system.api.vo.TenantRoutingDecisionVO;
import io.gitee.dqcer.mcdull.system.core.model.entity.DatasourceEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.TenantEntity;
import io.gitee.dqcer.mcdull.system.core.model.enums.TenantInitStatusEnum;
import io.gitee.dqcer.mcdull.system.core.web.service.DatasourceMetadataReader;
import io.gitee.dqcer.mcdull.system.core.web.service.ITenantAuthService;
import io.gitee.dqcer.mcdull.system.core.web.service.ITenantService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TenantDataSourceApiImplTest {

    private static final String KEY = "1024abcd1024abcd1024abcd1024abcd";

    @Test
    void getDataSourceKeyReturnsBase32EncodedKeyAndVersion() {
        TenantDataSourceApiImpl controller = new TenantDataSourceApiImpl();
        ReflectionTestUtils.setField(controller, "configuredKey", KEY);
        ReflectionTestUtils.setField(controller, "keyVersion", "v2");

        InnerResult<RemoteDataSourceKeyVO> result = controller.getDataSourceKey();

        assertEquals(true, result.isOk());
        RemoteDataSourceKeyVO vo = result.unwrap();
        assertEquals("v2", vo.getKeyVersion());
        assertArrayEquals(KEY.getBytes(StandardCharsets.UTF_8), Base32Codec.decode(vo.getKey()));
        assertFalse(vo.getKey().contains(KEY));
    }

    @Test
    void missingKeyIsRejected() {
        TenantDataSourceApiImpl controller = new TenantDataSourceApiImpl();
        ReflectionTestUtils.setField(controller, "configuredKey", "");

        InnerResult<RemoteDataSourceKeyVO> result = controller.getDataSourceKey();

        assertFalse(result.isOk());
    }

    @Test
    void administratorFlagDoesNotBypassTenantAuthorization() {
        ITenantAuthService tenantAuthService = mock(ITenantAuthService.class);
        when(tenantAuthService.authorizedTenantIds(7)).thenReturn(Set.of(2));
        TenantDataSourceApiImpl controller = new TenantDataSourceApiImpl();
        ReflectionTestUtils.setField(controller, "tenantAuthService", tenantAuthService);

        InnerResult<?> result = controller.getDataSourceRouting("7", 3, true);

        assertFalse(result.isOk());
        assertEquals(TenantCode.TENANT_FORBIDDEN.getCode(), result.getCode());
    }

    @Test
    void rowModeTenantRoutesToSharedDatasource() {
        ITenantService tenantService = mock(ITenantService.class);
        ITenantAuthService tenantAuthService = mock(ITenantAuthService.class);
        DatasourceMetadataReader reader = mock(DatasourceMetadataReader.class);
        when(tenantAuthService.authorizedTenantIds(7)).thenReturn(Set.of(3));

        TenantEntity tenant = new TenantEntity();
        tenant.setDatasourceId(99);
        tenant.setIsolationMode(2);
        tenant.setInitStatus(TenantInitStatusEnum.SUCCESS.getCode());
        when(tenantService.getEntity(3)).thenReturn(tenant);

        DatasourceEntity shared = new DatasourceEntity();
        shared.setJdbcUrl("jdbc:mysql://localhost:3306/shared_tenant");
        shared.setUsername("root");
        shared.setPasswordCipher("cipher");
        shared.setShared(true);
        when(reader.getShared()).thenReturn(shared);

        TenantDataSourceApiImpl controller = new TenantDataSourceApiImpl();
        ReflectionTestUtils.setField(controller, "tenantService", tenantService);
        ReflectionTestUtils.setField(controller, "tenantAuthService", tenantAuthService);
        ReflectionTestUtils.setField(controller, "datasourceMetadataReader", reader);

        InnerResult<TenantRoutingDecisionVO> result = controller.getDataSourceRouting("7", 3, false);

        assertEquals(true, result.isOk());
        TenantRoutingDecisionVO decision = result.unwrap();
        assertEquals(TenantRoutingDecision.ISOLATION_ROW, decision.getIsolationMode());
        RemoteTenantDataSourceInfoVO ds = decision.getDataSource();
        assertEquals(TenantRoutingDecision.ROW_SHARED_KEY, ds.getKey());
        assertEquals("jdbc:mysql://localhost:3306/shared_tenant", ds.getUrl());
        assertEquals(3, ds.getTenantId());
    }

    @Test
    void databaseModeTenantKeepsDedicatedDatasource() {
        ITenantService tenantService = mock(ITenantService.class);
        ITenantAuthService tenantAuthService = mock(ITenantAuthService.class);
        DatasourceMetadataReader reader = mock(DatasourceMetadataReader.class);
        when(tenantAuthService.authorizedTenantIds(7)).thenReturn(Set.of(4));

        TenantEntity tenant = new TenantEntity();
        tenant.setDatasourceId(1);
        tenant.setIsolationMode(1);
        tenant.setInitStatus(TenantInitStatusEnum.SUCCESS.getCode());
        when(tenantService.getEntity(4)).thenReturn(tenant);

        DatasourceEntity dedicated = new DatasourceEntity();
        dedicated.setJdbcUrl("jdbc:mysql://localhost:3306/platform");
        dedicated.setUsername("root");
        dedicated.setPasswordCipher("cipher");
        when(reader.getById(1)).thenReturn(dedicated);

        TenantDataSourceApiImpl controller = new TenantDataSourceApiImpl();
        ReflectionTestUtils.setField(controller, "tenantService", tenantService);
        ReflectionTestUtils.setField(controller, "tenantAuthService", tenantAuthService);
        ReflectionTestUtils.setField(controller, "datasourceMetadataReader", reader);

        InnerResult<TenantRoutingDecisionVO> result = controller.getDataSourceRouting("7", 4, false);

        assertEquals(true, result.isOk());
        TenantRoutingDecisionVO decision = result.unwrap();
        assertEquals(TenantRoutingDecision.ISOLATION_DATABASE, decision.getIsolationMode());
        assertEquals("tenant_4", decision.getDataSource().getKey());
        assertEquals("jdbc:mysql://localhost:3306/tenant_4", decision.getDataSource().getUrl());
    }

    @Test
    void getDataSourceForInternalSkipsUserAuthorization() {
        ITenantService tenantService = mock(ITenantService.class);
        DatasourceMetadataReader reader = mock(DatasourceMetadataReader.class);
        TenantEntity tenant = new TenantEntity();
        tenant.setIsolationMode(2);
        tenant.setInitStatus(TenantInitStatusEnum.SUCCESS.getCode());
        when(tenantService.getEntity(3)).thenReturn(tenant);

        DatasourceEntity shared = new DatasourceEntity();
        shared.setJdbcUrl("jdbc:mysql://localhost:3306/shared_tenant");
        shared.setUsername("root");
        shared.setPasswordCipher("cipher");
        when(reader.getShared()).thenReturn(shared);

        TenantDataSourceApiImpl controller = new TenantDataSourceApiImpl();
        ReflectionTestUtils.setField(controller, "tenantService", tenantService);
        ReflectionTestUtils.setField(controller, "datasourceMetadataReader", reader);
        // 故意不注入 tenantAuthService：内部通道不得依赖用户-租户授权

        InnerResult<TenantRoutingDecisionVO> result = controller.getDataSourceForInternal(3);

        assertEquals(true, result.isOk());
        TenantRoutingDecisionVO decision = result.unwrap();
        assertEquals(TenantRoutingDecision.ISOLATION_ROW, decision.getIsolationMode());
        assertEquals(TenantRoutingDecision.ROW_SHARED_KEY, decision.getDataSource().getKey());
    }

    @Test
    void getDataSourceForInternalRejectsInvalidTenantId() {
        TenantDataSourceApiImpl controller = new TenantDataSourceApiImpl();
        assertFalse(controller.getDataSourceForInternal(null).isOk());
        assertFalse(controller.getDataSourceForInternal(0).isOk());
    }
}
