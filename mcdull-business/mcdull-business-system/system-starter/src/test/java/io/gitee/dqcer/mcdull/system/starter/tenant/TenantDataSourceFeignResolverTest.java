package io.gitee.dqcer.mcdull.system.starter.tenant;

import io.gitee.dqcer.mcdull.framework.base.exception.TenantRoutingException;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.framework.base.wrapper.TenantCode;
import io.gitee.dqcer.mcdull.framework.redis.cache.ICache;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantRoutingDecision;
import io.gitee.dqcer.mcdull.system.api.crypto.DataSourceCipher;
import io.gitee.dqcer.mcdull.system.api.service.TenantDataSourceApi;
import io.gitee.dqcer.mcdull.system.api.vo.RemoteTenantDataSourceInfoVO;
import io.gitee.dqcer.mcdull.system.api.vo.TenantRoutingDecisionVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantDataSourceFeignResolverTest {

    @Mock
    private ICache cache;

    @Mock
    private DataSourceCipher dataSourceCipher;

    @Mock
    private TenantDataSourceApi tenantDataSourceApi;

    @InjectMocks
    private TenantDataSourceFeignResolver resolver;

    @Test
    void resolveRoutingFromCacheReturnsDecryptedDataSource() {
        TenantRoutingDecisionVO cachedDecision = authorizedDecision();
        when(cache.getPrefixed("tenant:route:1:12:false", TenantRoutingDecisionVO.class))
                .thenReturn(cachedDecision);
        when(dataSourceCipher.decrypt("CIPHER")).thenReturn("PLAIN");

        TenantRoutingDecision decision = resolver.resolveRouting("1", 12, false);

        assertTrue(decision.authorized());
        assertEquals("PLAIN", decision.dataSource().password());
        assertEquals("tenant_12", decision.dataSource().key());
        assertEquals("CIPHER", cachedDecision.getDataSource().getPassword());
    }

    @Test
    void resolveRoutingCallsAggregateApiOnceOnCacheMiss() {
        when(cache.getPrefixed("tenant:route:1:12:false", TenantRoutingDecisionVO.class)).thenReturn(null);
        when(tenantDataSourceApi.getDataSourceRouting("1", 12, false))
                .thenReturn(InnerResult.success(authorizedDecision()));
        when(dataSourceCipher.decrypt("CIPHER")).thenReturn("PLAIN");

        TenantRoutingDecision decision = resolver.resolveRouting("1", 12, false);

        assertTrue(decision.authorized());
        verify(tenantDataSourceApi, times(1)).getDataSourceRouting("1", 12, false);
        verify(cache, times(1)).putPrefixed(
                eq("tenant:route:1:12:false"),
                any(TenantRoutingDecisionVO.class),
                anyLong());
    }

    @Test
    void resolveRoutingDeniedDoesNotDecryptDataSource() {
        when(cache.getPrefixed("tenant:route:2:12:false", TenantRoutingDecisionVO.class)).thenReturn(null);
        when(tenantDataSourceApi.getDataSourceRouting("2", 12, false))
                .thenReturn(InnerResult.error(TenantCode.TENANT_FORBIDDEN));

        TenantRoutingDecision decision = resolver.resolveRouting("2", 12, false);

        assertFalse(decision.authorized());
        verify(dataSourceCipher, never()).decrypt(anyString());
        verify(cache, never()).putPrefixed(anyString(), any(), anyLong());
    }

    @Test
    void resolveForInternalUsesDedicatedEndpointWithoutUserAuthorization() {
        when(tenantDataSourceApi.getDataSourceForInternal(12))
                .thenReturn(InnerResult.success(authorizedDecision()));
        when(dataSourceCipher.decrypt("CIPHER")).thenReturn("PLAIN");

        TenantRoutingDecision decision = resolver.resolveForInternal(12);

        assertTrue(decision.authorized());
        assertEquals("PLAIN", decision.dataSource().password());
        assertEquals("tenant_12", decision.dataSource().key());
        assertEquals(TenantRoutingDecision.ISOLATION_DATABASE, decision.isolationMode());
        verify(tenantDataSourceApi, times(1)).getDataSourceForInternal(12);
        verify(tenantDataSourceApi, never()).getDataSourceRouting(any(), any(), any());
    }

    @Test
    void resolveForInternalFailsClosedWhenUpstreamDenied() {
        when(tenantDataSourceApi.getDataSourceForInternal(12))
                .thenReturn(InnerResult.error(TenantCode.TENANT_FORBIDDEN));

        assertThrows(TenantRoutingException.class, () -> resolver.resolveForInternal(12));
        verify(dataSourceCipher, never()).decrypt(anyString());
    }

    @Test
    void resolveForInternalRejectsInvalidTenantId() {
        assertThrows(TenantRoutingException.class, () -> resolver.resolveForInternal(null));
        assertThrows(TenantRoutingException.class, () -> resolver.resolveForInternal(0));
    }

    private TenantRoutingDecisionVO authorizedDecision() {
        TenantRoutingDecisionVO decision = new TenantRoutingDecisionVO();
        decision.setAuthorized(true);
        decision.setDataSource(cachedVo());
        return decision;
    }

    private RemoteTenantDataSourceInfoVO cachedVo() {
        RemoteTenantDataSourceInfoVO vo = new RemoteTenantDataSourceInfoVO();
        vo.setKey("tenant_12");
        vo.setTenantId(12);
        vo.setUrl("jdbc:mysql://localhost:3306/tenant_12");
        vo.setUsername("root");
        vo.setPassword("CIPHER");
        return vo;
    }
}
