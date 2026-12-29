package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import io.gitee.dqcer.mcdull.system.core.model.entity.MenuEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.TenantEntity;
import io.gitee.dqcer.mcdull.system.core.web.mapper.MenuMapper;
import io.gitee.dqcer.mcdull.system.core.web.mapper.TenantMenuMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PortalServiceImplTest {

    private PortalServiceImpl service;

    private TenantMenuMapper tenantMenuMapper;

    private MenuMapper menuMapper;

    @BeforeEach
    void setUp() {
        service = new PortalServiceImpl();
        tenantMenuMapper = mock(TenantMenuMapper.class);
        menuMapper = mock(MenuMapper.class);
        ReflectionTestUtils.setField(service, "tenantMenuMapper", tenantMenuMapper);
        ReflectionTestUtils.setField(service, "menuMapper", menuMapper);
    }

    @Test
    @SuppressWarnings("unchecked")
    void tenantAdminSeesWhitelistedTicketAppWithoutOpenedApplication() {
        when(tenantMenuMapper.selectMenuIdsByTenantId(12)).thenReturn(Set.of(9000, 9001));
        when(menuMapper.selectBatchIds(Set.of(9000, 9001)))
                .thenReturn(List.of(menu(9000, "ticket"), menu(9001, "ticket")));

        Set<String> apps = invoke(12, tenant("[\"system\"]"), true, Set.of("system"));

        assertEquals(Set.of("ticket"), apps);
    }

    @Test
    @SuppressWarnings("unchecked")
    void normalUserRequiresBothOpenedApplicationAndWhitelist() {
        when(tenantMenuMapper.selectMenuIdsByTenantId(12)).thenReturn(Set.of(9000, 100));
        when(menuMapper.selectBatchIds(Set.of(9000, 100)))
                .thenReturn(List.of(menu(9000, "ticket"), menu(100, "workflow")));

        Set<String> apps = invoke(12, tenant("[\"system\",\"workflow\"]"), false, Set.of("system", "workflow"));

        assertEquals(Set.of("workflow"), apps);
    }

    @Test
    void emptyWhitelistExposesNoTenantApp() {
        when(tenantMenuMapper.selectMenuIdsByTenantId(12)).thenReturn(Collections.emptySet());

        assertTrue(invoke(12, tenant("[\"system\",\"ticket\"]"), true, Set.of("system", "ticket")).isEmpty());
    }

    @Test
    void inactiveMenuDoesNotExposeApp() {
        MenuEntity inactive = menu(9000, "ticket");
        inactive.setInactive(true);
        when(tenantMenuMapper.selectMenuIdsByTenantId(12)).thenReturn(Set.of(9000));
        when(menuMapper.selectBatchIds(Set.of(9000))).thenReturn(List.of(inactive));

        assertTrue(invoke(12, tenant("[\"system\",\"ticket\"]"), true, Set.of("system", "ticket")).isEmpty());
    }

    @Test
    void nullTenantReturnsEmpty() {
        assertTrue(invoke(null, null, true, Collections.emptySet()).isEmpty());
    }

    @SuppressWarnings("unchecked")
    private Set<String> invoke(Integer tenantId, TenantEntity tenant, boolean administrator, Set<String> applicationCodes) {
        return (Set<String>) ReflectionTestUtils.invokeMethod(
                service, "tenantEnabledApps", tenantId, tenant, administrator, applicationCodes);
    }

    private TenantEntity tenant(String applicationCodes) {
        TenantEntity entity = new TenantEntity();
        entity.setId(12);
        entity.setApplicationCode(applicationCodes);
        return entity;
    }

    private MenuEntity menu(Integer id, String applicationCode) {
        MenuEntity entity = new MenuEntity();
        entity.setId(id);
        entity.setApplicationCode(applicationCode);
        entity.setInactive(false);
        return entity;
    }
}
