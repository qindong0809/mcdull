package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.system.core.model.entity.UserEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.MenuVO;
import io.gitee.dqcer.mcdull.system.core.web.service.ITenantAuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LoginServiceImplMenuFilterTest {

    private LoginServiceImpl service;

    private ITenantAuthService tenantAuthService;

    @BeforeEach
    void setUp() {
        service = new LoginServiceImpl();
        tenantAuthService = mock(ITenantAuthService.class);
        ReflectionTestUtils.setField(service, "tenantAuthService", tenantAuthService);
        when(tenantAuthService.authorizedTenantIds(anyInt())).thenReturn(Set.of(12));
    }

    @Test
    void emptyWhitelistKeepsOnlyPlatformMenus() {
        MenuVO tenantMenu = menu(1, "workflow");
        MenuVO platformMenu = menu(2, "system");
        when(tenantAuthService.applicationCodes(12)).thenReturn(List.of("workflow"));
        when(tenantAuthService.menuIds(12)).thenReturn(Collections.emptySet());

        List<MenuVO> result = filter(List.of(tenantMenu, platformMenu));

        assertEquals(1, result.size());
        assertEquals(2, result.get(0).getMenuId());
    }

    @Test
    void noMatchedTenantMenuReturnsEmptyInsteadOfAllMenus() {
        MenuVO tenantMenu = menu(1, "workflow");
        when(tenantAuthService.applicationCodes(12)).thenReturn(List.of("hr"));
        when(tenantAuthService.menuIds(12)).thenReturn(Set.of(1));

        List<MenuVO> result = filter(List.of(tenantMenu));

        assertTrue(result.isEmpty());
    }

    @Test
    @SuppressWarnings("unchecked")
    void administratorMenusAreKeptByApplicationCode() {
        MenuVO administratorMenu = menu(500, "platform");
        administratorMenu.setCode("platform:tenant:query");
        MenuVO systemMenu = menu(1, "system");
        systemMenu.setCode("system:user:query");

        List<MenuVO> result = (List<MenuVO>) ReflectionTestUtils.invokeMethod(
                service, "filterMenuByApp", List.of(administratorMenu, systemMenu), "platform");

        assertEquals(1, result.size());
        assertEquals(500, result.get(0).getMenuId());
    }

    @Test
    void administratorFlagDoesNotBypassTenantAuthorization() {
        UserEntity admin = new UserEntity();
        admin.setId(7);
        admin.setAdministratorFlag(true);

        assertThrows(BusinessException.class,
                () -> ReflectionTestUtils.invokeMethod(service, "filterMenuByTenant",
                        List.of(menu(1, "workflow")), 99, admin));

        verify(tenantAuthService).authorizedTenantIds(7);
    }

    @Test
    @SuppressWarnings("unchecked")
    void tenantAdminSeesAllWhitelistedMenusRegardlessOfApplicationCodes() {
        UserEntity admin = new UserEntity();
        admin.setId(7);
        admin.setAdministratorFlag(true);
        MenuVO workflowMenu = menu(1, "workflow");
        MenuVO ticketMenu = menu(3, "ticket");
        MenuVO platformMenu = menu(2, "system");
        // 应用开通列表不含 workflow/ticket，但菜单白名单包含它们
        when(tenantAuthService.applicationCodes(12)).thenReturn(List.of("hr"));
        when(tenantAuthService.menuIds(12)).thenReturn(Set.of(1, 3));

        List<MenuVO> result = (List<MenuVO>) ReflectionTestUtils.invokeMethod(
                service, "filterMenuByTenant", List.of(workflowMenu, ticketMenu, platformMenu), 12, admin);

        assertEquals(3, result.size());
        assertTrue(result.stream().map(MenuVO::getMenuId).toList().containsAll(List.of(1, 3, 2)));
    }

    @Test
    @SuppressWarnings("unchecked")
    void tenantAdminEmptyWhitelistStillKeepsOnlyPlatformMenus() {
        UserEntity admin = new UserEntity();
        admin.setId(7);
        admin.setAdministratorFlag(true);
        when(tenantAuthService.applicationCodes(12)).thenReturn(List.of("workflow"));
        when(tenantAuthService.menuIds(12)).thenReturn(Collections.emptySet());

        List<MenuVO> result = (List<MenuVO>) ReflectionTestUtils.invokeMethod(
                service, "filterMenuByTenant", List.of(menu(1, "workflow"), menu(2, "system")), 12, admin);

        assertEquals(1, result.size());
        assertEquals(2, result.get(0).getMenuId());
    }

    @SuppressWarnings("unchecked")
    private List<MenuVO> filter(List<MenuVO> menus) {
        UserEntity user = new UserEntity();
        user.setId(1);
        return (List<MenuVO>) ReflectionTestUtils.invokeMethod(
                service, "filterMenuByTenant", menus, 12, user);
    }

    private MenuVO menu(Integer id, String applicationCode) {
        MenuVO vo = new MenuVO();
        vo.setMenuId(id);
        vo.setApplicationCode(applicationCode);
        return vo;
    }
}
