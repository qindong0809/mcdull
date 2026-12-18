package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.system.api.constants.AuditCatalogCode;
import io.gitee.dqcer.mcdull.system.core.model.entity.RoleEntity;
import io.gitee.dqcer.mcdull.system.core.web.mapper.RoleMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.IBizAuditService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RoleServiceImplAuditTest {

    private RoleServiceImpl service;
    private RoleMapper roleMapper;
    private IBizAuditService bizAuditService;

    @BeforeEach
    void setUp() {
        service = new RoleServiceImpl();
        roleMapper = mock(RoleMapper.class);
        bizAuditService = mock(IBizAuditService.class);
        ReflectionTestUtils.setField(service, "baseMapper", roleMapper);
        ReflectionTestUtils.setField(service, "bizAuditService", bizAuditService);
        UserContextHolder.clearSession();
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clearSession();
    }

    @Test
    @DisplayName("无会话环境下删除角色，审计目录码仍显式取自角色管理目录")
    void deleteAuditsWithExplicitRoleCatalogWithoutSession() {
        RoleEntity role = new RoleEntity();
        role.setId(7);
        role.setRoleName("管理员");
        when(roleMapper.selectById(7)).thenReturn(role);
        when(roleMapper.deleteById(7)).thenReturn(1);

        service.delete(7);

        verify(bizAuditService).saveByDeleteEnum(any(), eq(AuditCatalogCode.SYSTEM_ROLE),
                eq("管理员"), eq(7), isNull());
    }
}
