package io.gitee.dqcer.mcdull.framework.mysql.interceptor;

import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.constants.HttpHeaderConstants;
import io.gitee.dqcer.mcdull.framework.base.exception.TenantRoutingException;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantContext;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantIsolationMode;
import io.gitee.dqcer.mcdull.framework.base.storage.UnifySession;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.framework.mysql.config.DynamicContextHolder;
import io.gitee.dqcer.mcdull.framework.mysql.properties.DataSourceProperties;
import io.gitee.dqcer.mcdull.framework.mysql.properties.TenantRoutingMode;
import io.gitee.dqcer.mcdull.framework.mysql.properties.TenantRoutingProperties;
import io.gitee.dqcer.mcdull.framework.mysql.routing.SwitchableDataSource;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantDataSourceResolver;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantRoutingDecision;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DynamicDatasourceInterceptorTest {

    private SwitchableDataSource switchableDataSource;
    private DataSourceProperties properties;
    private TenantRoutingProperties routingProperties;
    private ObjectProvider<TenantDataSourceResolver> resolverProvider;
    private TenantDataSourceResolver resolver;
    private DynamicDatasourceInterceptor interceptor;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        switchableDataSource = mock(SwitchableDataSource.class);
        properties = new DataSourceProperties();
        routingProperties = new TenantRoutingProperties();
        routingProperties.setMode(TenantRoutingMode.TENANT);

        resolver = enabledResolver(validDataSource());
        resolverProvider = mock(ObjectProvider.class);
        when(resolverProvider.orderedStream()).thenAnswer(inv -> Stream.of(resolver));

        interceptor = new DynamicDatasourceInterceptor(
                switchableDataSource, properties, routingProperties, resolverProvider);
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        DynamicContextHolder.clear();
        UserContextHolder.clearSession();
        TenantContext.clear();
    }

    @AfterEach
    void tearDown() {
        DynamicContextHolder.clear();
        UserContextHolder.clearSession();
        TenantContext.clear();
    }

    private void session(String userId, Set<Integer> tenantIds) {
        UnifySession session = new UnifySession();
        session.setUserId(userId);
        session.setTenantIds(tenantIds);
        UserContextHolder.setSession(session);
    }

    @Test
    void shouldUseMasterWhenMetadataModeConfigured() {
        routingProperties.setMode(TenantRoutingMode.METADATA);
        properties.setUrl("jdbc:mysql://localhost:3306/master");
        request.addHeader(HttpHeaderConstants.T_ID, "42");

        assertTrue(interceptor.preHandle(request, response, new Object()));
    }

    @Test
    void shouldBindAndUnbindDefaultSourceInMetadataMode() {
        routingProperties.setMode(TenantRoutingMode.METADATA);

        assertTrue(interceptor.preHandle(request, response, new Object()));
        verify(switchableDataSource).switchDataSource();

        interceptor.afterCompletion(request, response, new Object(), null);
        verify(switchableDataSource).removeDataSource();
    }

    @Test
    void shouldRejectWhenTenantModeHasMasterUrl() {
        properties.setUrl("jdbc:mysql://localhost:3306/master");
        session("1", Set.of(42));
        request.addHeader(HttpHeaderConstants.T_ID, "42");

        assertThrows(TenantRoutingException.class,
                () -> interceptor.preHandle(request, response, new Object()));
    }

    @Test
    void shouldThrowRequiredWhenTenantHeaderMissing() {
        session("1", Set.of(42));

        assertThrows(TenantRoutingException.class,
                () -> interceptor.preHandle(request, response, new Object()));
    }

    @Test
    void shouldThrowForbiddenWhenTenantNotAuthorized() {
        resolver = new TenantDataSourceResolver() {
            @Override
            public TenantRoutingDecision resolveRouting(String userId,
                                                        Integer tenantId,
                                                        Boolean administratorFlag) {
                return new TenantRoutingDecision(false, null);
            }
        };
        session("1", Set.of(43));
        request.addHeader(HttpHeaderConstants.T_ID, "42");

        TenantRoutingException ex = assertThrows(TenantRoutingException.class,
                () -> interceptor.preHandle(request, response, new Object()));
        assertEquals("system.tenant.forbidden", ex.getMessageCode());
    }

    @Test
    void shouldRejectWhenResolverReturnsNull() {
        resolver = new TenantDataSourceResolver() {
            @Override
            public TenantRoutingDecision resolveRouting(String userId,
                                                        Integer tenantId,
                                                        Boolean administratorFlag) {
                return new TenantRoutingDecision(true, null);
            }
        };
        session("1", Set.of(42));
        request.addHeader(HttpHeaderConstants.T_ID, "42");
        DynamicContextHolder.push("master");

        assertThrows(TenantRoutingException.class,
                () -> interceptor.preHandle(request, response, new Object()));
        assertEquals("master", DynamicContextHolder.peek());
    }

    @Test
    void shouldPushTenantKeyWhenResolverReturns() {
        when(switchableDataSource.containsDataSource("tenant_42")).thenReturn(true);
        session("1", Set.of(42));
        request.addHeader(HttpHeaderConstants.T_ID, "42");

        assertTrue(interceptor.preHandle(request, response, new Object()));
        assertEquals("tenant_42", DynamicContextHolder.peek());
    }

    @Test
    void shouldPopTenantKeyWhenRequestCompletes() {
        when(switchableDataSource.containsDataSource("tenant_42")).thenReturn(true);
        session("1", Set.of(42));
        request.addHeader(HttpHeaderConstants.T_ID, "42");
        assertTrue(interceptor.preHandle(request, response, new Object()));

        interceptor.afterCompletion(request, response, new Object(), null);

        assertNull(DynamicContextHolder.peek(), "租户路由未出栈，后续请求会静默查到上个租户的库");
    }

    @Test
    void shouldClearEntireStackWhenTopMismatch() {
        when(switchableDataSource.containsDataSource("tenant_42")).thenReturn(true);
        session("1", Set.of(42));
        request.addHeader(HttpHeaderConstants.T_ID, "42");
        assertTrue(interceptor.preHandle(request, response, new Object()));
        DynamicContextHolder.push("unexpected");

        interceptor.afterCompletion(request, response, new Object(), null);

        assertNull(DynamicContextHolder.peek(), "栈顶被篡改时必须整体清空，不能留半截栈");
    }

    @Test
    void shouldPreserveOuterStackWhenNested() {
        when(switchableDataSource.containsDataSource("tenant_42")).thenReturn(true);
        session("1", Set.of(42));
        request.addHeader(HttpHeaderConstants.T_ID, "42");
        DynamicContextHolder.push("outer");
        assertTrue(interceptor.preHandle(request, response, new Object()));

        interceptor.afterCompletion(request, response, new Object(), null);

        assertEquals("outer", DynamicContextHolder.peek(), "外层路由被误弹，嵌套调用会查错库");
        assertEquals(1, DynamicContextHolder.getAll().size());
    }

    @Test
    void shouldBindTenantContextAfterAuthorizationAndClearOnCompletion() {
        when(switchableDataSource.containsDataSource("tenant_42")).thenReturn(true);
        session("1", Set.of(42));
        request.addHeader(HttpHeaderConstants.T_ID, "42");

        assertTrue(interceptor.preHandle(request, response, new Object()));
        assertEquals("42", TenantContext.currentTenantId());
        assertEquals(TenantIsolationMode.DATABASE, TenantContext.currentMode());

        interceptor.afterCompletion(request, response, new Object(), null);
        assertNull(TenantContext.current(), "请求结束后租户上下文必须清理，避免污染后续请求");
    }

    @Test
    void shouldBindIsolationModeFromDecision() {
        when(switchableDataSource.containsDataSource("tenant_42")).thenReturn(true);
        resolver = enabledResolver(validDataSource(), TenantRoutingDecision.ISOLATION_DATABASE);
        resolverProvider = mock(ObjectProvider.class);
        when(resolverProvider.orderedStream()).thenAnswer(inv -> Stream.of(resolver));
        interceptor = new DynamicDatasourceInterceptor(
                switchableDataSource, properties, routingProperties, resolverProvider);
        session("1", Set.of(42));
        request.addHeader(HttpHeaderConstants.T_ID, "42");

        assertTrue(interceptor.preHandle(request, response, new Object()));
        assertEquals(TenantIsolationMode.DATABASE, TenantContext.currentMode());
    }

    @Test
    void shouldAcceptSharedKeyForRowMode() {
        TenantRoutingDecision.DataSource shared = new TenantRoutingDecision.DataSource(
                TenantRoutingDecision.ROW_SHARED_KEY, 42,
                "jdbc:mysql://localhost:3306/shared_tenant", "root", "pwd");
        when(switchableDataSource.containsDataSource(TenantRoutingDecision.ROW_SHARED_KEY)).thenReturn(true);
        resolver = enabledResolver(shared, TenantRoutingDecision.ISOLATION_ROW);
        resolverProvider = mock(ObjectProvider.class);
        when(resolverProvider.orderedStream()).thenAnswer(inv -> Stream.of(resolver));
        interceptor = new DynamicDatasourceInterceptor(
                switchableDataSource, properties, routingProperties, resolverProvider);
        session("1", Set.of(42));
        request.addHeader(HttpHeaderConstants.T_ID, "42");

        assertTrue(interceptor.preHandle(request, response, new Object()));
        assertEquals(TenantRoutingDecision.ROW_SHARED_KEY, DynamicContextHolder.peek());
        assertEquals("42", TenantContext.currentTenantId());
        assertEquals(TenantIsolationMode.ROW, TenantContext.currentMode());
    }

    @Test
    void shouldRejectSharedKeyForDatabaseMode() {
        TenantRoutingDecision.DataSource shared = new TenantRoutingDecision.DataSource(
                TenantRoutingDecision.ROW_SHARED_KEY, 42,
                "jdbc:mysql://localhost:3306/shared_tenant", "root", "pwd");
        resolver = enabledResolver(shared, TenantRoutingDecision.ISOLATION_DATABASE);
        resolverProvider = mock(ObjectProvider.class);
        when(resolverProvider.orderedStream()).thenAnswer(inv -> Stream.of(resolver));
        interceptor = new DynamicDatasourceInterceptor(
                switchableDataSource, properties, routingProperties, resolverProvider);
        session("1", Set.of(42));
        request.addHeader(HttpHeaderConstants.T_ID, "42");

        assertThrows(TenantRoutingException.class,
                () -> interceptor.preHandle(request, response, new Object()));
    }

    @Test
    void shouldBindTenantContextForTrustedInternalCallWithoutUserSession() {
        TenantRoutingDecision.DataSource shared = new TenantRoutingDecision.DataSource(
                TenantRoutingDecision.ROW_SHARED_KEY, 42,
                "jdbc:mysql://localhost:3306/shared_tenant", "root", "pwd");
        when(switchableDataSource.containsDataSource(TenantRoutingDecision.ROW_SHARED_KEY)).thenReturn(true);
        resolver = internalResolver(shared, TenantRoutingDecision.ISOLATION_ROW);
        resolverProvider = mock(ObjectProvider.class);
        when(resolverProvider.orderedStream()).thenAnswer(inv -> Stream.of(resolver));
        interceptor = new DynamicDatasourceInterceptor(
                switchableDataSource, properties, routingProperties, resolverProvider);
        // 无用户登录态，内部可信通道
        request.setRequestURI("/inner/workflow/callback");
        request.addHeader(HttpHeaderConstants.T_ID, "42");
        request.setAttribute(GlobalConstant.INTERNAL_TRUSTED_ATTR, Boolean.TRUE);

        assertTrue(interceptor.preHandle(request, response, new Object()));
        assertEquals(TenantRoutingDecision.ROW_SHARED_KEY, DynamicContextHolder.peek());
        assertEquals("42", TenantContext.currentTenantId());
        assertEquals(TenantIsolationMode.ROW, TenantContext.currentMode());

        interceptor.afterCompletion(request, response, new Object(), null);
        assertNull(TenantContext.current());
        assertNull(DynamicContextHolder.peek());
    }

    @Test
    void shouldBindDatabaseModeForTrustedInternalCall() {
        when(switchableDataSource.containsDataSource("tenant_42")).thenReturn(true);
        resolver = internalResolver(validDataSource(), TenantRoutingDecision.ISOLATION_DATABASE);
        resolverProvider = mock(ObjectProvider.class);
        when(resolverProvider.orderedStream()).thenAnswer(inv -> Stream.of(resolver));
        interceptor = new DynamicDatasourceInterceptor(
                switchableDataSource, properties, routingProperties, resolverProvider);
        request.setRequestURI("/inner/workflow/callback");
        request.addHeader(HttpHeaderConstants.T_ID, "42");
        request.setAttribute(GlobalConstant.INTERNAL_TRUSTED_ATTR, Boolean.TRUE);

        assertTrue(interceptor.preHandle(request, response, new Object()));
        assertEquals("tenant_42", DynamicContextHolder.peek());
        assertEquals(TenantIsolationMode.DATABASE, TenantContext.currentMode());
    }

    @Test
    void shouldRejectInternalCallWithoutTrustedMark() {
        request.setRequestURI("/inner/workflow/callback");
        request.addHeader(HttpHeaderConstants.T_ID, "42");
        // 无 INTERNAL_TRUSTED_ATTR，必须走用户授权路径并因无会话而拒绝
        assertThrows(TenantRoutingException.class,
                () -> interceptor.preHandle(request, response, new Object()));
    }

    @Test
    void shouldRejectTrustedMarkOutsideInnerPath() {
        request.setRequestURI("/platform/workflow/callback");
        request.addHeader(HttpHeaderConstants.T_ID, "42");
        request.setAttribute(GlobalConstant.INTERNAL_TRUSTED_ATTR, Boolean.TRUE);
        // 非 /inner/** 路径不可采信透传 tid，走用户授权路径并因无会话而拒绝
        assertThrows(TenantRoutingException.class,
                () -> interceptor.preHandle(request, response, new Object()));
    }

    private TenantDataSourceResolver internalResolver(TenantRoutingDecision.DataSource ds, int isolationMode) {
        return new TenantDataSourceResolver() {
            @Override
            public TenantRoutingDecision resolveRouting(String userId,
                                                        Integer tenantId,
                                                        Boolean administratorFlag) {
                throw new IllegalStateException("internal call must not use user authorization resolver");
            }

            @Override
            public TenantRoutingDecision resolveForInternal(Integer tenantId) {
                return new TenantRoutingDecision(true, ds, isolationMode);
            }
        };
    }

    private TenantDataSourceResolver enabledResolver(TenantRoutingDecision.DataSource ds) {
        return enabledResolver(ds, TenantRoutingDecision.ISOLATION_DATABASE);
    }

    private TenantDataSourceResolver enabledResolver(TenantRoutingDecision.DataSource ds, int isolationMode) {
        return new TenantDataSourceResolver() {
            @Override
            public TenantRoutingDecision resolveRouting(String userId,
                                                        Integer tenantId,
                                                        Boolean administratorFlag) {
                return new TenantRoutingDecision(true, ds, isolationMode);
            }
        };
    }

    private TenantRoutingDecision.DataSource validDataSource() {
        return new TenantRoutingDecision.DataSource(
                "tenant_42",
                42,
                "jdbc:mysql://localhost:3306/tenant_42",
                "root",
                "pwd");
    }
}
