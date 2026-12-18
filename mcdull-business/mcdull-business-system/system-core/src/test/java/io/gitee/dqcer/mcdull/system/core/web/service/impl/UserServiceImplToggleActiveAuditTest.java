package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import io.gitee.dqcer.mcdull.framework.base.storage.UnifySession;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.system.api.constants.AuditCatalogCode;
import io.gitee.dqcer.mcdull.system.core.model.command.AuditActor;
import io.gitee.dqcer.mcdull.system.core.model.entity.UserEntity;
import io.gitee.dqcer.mcdull.system.core.web.mapper.UserMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.IBizAuditService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceImplToggleActiveAuditTest {

    private UserServiceImpl service;
    private UserMapper userMapper;
    private IBizAuditService bizAuditService;

    @BeforeEach
    void setUp() {
        service = new UserServiceImpl();
        userMapper = mock(UserMapper.class);
        bizAuditService = mock(IBizAuditService.class);
        ReflectionTestUtils.setField(service, "baseMapper", userMapper);
        ReflectionTestUtils.setField(service, "bizAuditService", bizAuditService);

        UnifySession session = new UnifySession();
        session.setTraceId("trace-toggle-audit");
        session.setUserId("9");
        session.setLoginName("zhangsan");
        UserContextHolder.setSession(session);
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clearSession();
    }

    @Test
    @DisplayName("启用用户被禁用时，审计动作应记录为停用")
    void disablesActiveUserAndAuditsDisable() {
        when(userMapper.selectById(7)).thenReturn(user(7, false));
        when(userMapper.updateById(any(UserEntity.class))).thenReturn(1);

        service.toggleActive(7);

        ArgumentCaptor<UserEntity> entityCaptor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userMapper).updateById(entityCaptor.capture());
        assertEquals(Boolean.TRUE, entityCaptor.getValue().getInactive());
        verify(bizAuditService).saveByStatusEnum(eq(AuditActor.of(9, "zhangsan")), eq(AuditCatalogCode.SYSTEM_USER),
                eq("张三"), eq(7), eq(false), isNull());
    }

    @Test
    @DisplayName("停用用户被启用时，审计动作应记录为启用")
    void enablesInactiveUserAndAuditsEnable() {
        when(userMapper.selectById(7)).thenReturn(user(7, true));
        when(userMapper.updateById(any(UserEntity.class))).thenReturn(1);

        service.toggleActive(7);

        ArgumentCaptor<UserEntity> entityCaptor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userMapper).updateById(entityCaptor.capture());
        assertEquals(Boolean.FALSE, entityCaptor.getValue().getInactive());
        verify(bizAuditService).saveByStatusEnum(eq(AuditActor.of(9, "zhangsan")), eq(AuditCatalogCode.SYSTEM_USER),
                eq("张三"), eq(7), eq(true), isNull());
    }

    private UserEntity user(Integer id, boolean inactive) {
        UserEntity entity = new UserEntity();
        entity.setId(id);
        entity.setActualName("张三");
        entity.setInactive(inactive);
        entity.setAdministratorFlag(false);
        return entity;
    }
}
