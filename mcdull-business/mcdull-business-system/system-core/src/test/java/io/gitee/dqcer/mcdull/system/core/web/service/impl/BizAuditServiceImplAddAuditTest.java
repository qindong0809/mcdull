package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import io.gitee.dqcer.mcdull.framework.base.storage.UnifySession;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.system.core.model.audit.UserAudit;
import io.gitee.dqcer.mcdull.system.core.model.command.AuditActor;
import io.gitee.dqcer.mcdull.system.core.model.entity.BizAuditEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.BizAuditFieldEntity;
import io.gitee.dqcer.mcdull.system.core.web.mapper.BizAuditMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.IBizAuditFieldService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BizAuditServiceImplAddAuditTest {

    private BizAuditServiceImpl service;
    private BizAuditMapper baseMapper;
    private IBizAuditFieldService bizAuditFieldService;

    @BeforeEach
    void setUp() {
        baseMapper = mock(BizAuditMapper.class);
        bizAuditFieldService = mock(IBizAuditFieldService.class);

        BizAuditWriter writer = new BizAuditWriter();
        ReflectionTestUtils.setField(writer, "bizAuditMapper", baseMapper);
        ReflectionTestUtils.setField(writer, "bizAuditFieldService", bizAuditFieldService);

        service = new BizAuditServiceImpl();
        ReflectionTestUtils.setField(service, "bizAuditWriter", writer);

        UnifySession session = new UnifySession();
        session.setTraceId("trace-add-audit");
        session.setLoginName("zhangsan");
        session.setUserId("9");
        session.setPermissionCode("system:user:write");
        session.setNow(new Date());
        UserContextHolder.setSession(session);
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clearSession();
    }

    @Test
    @DisplayName("新增审计应保存新值字段明细并生成可搜索摘要")
    @SuppressWarnings("unchecked")
    void savesAddAuditFieldsFromNewAuditBean() {
        when(baseMapper.insert(any(BizAuditEntity.class))).thenReturn(1);

        UserAudit audit = new UserAudit();
        audit.setLoginName("lisi");
        audit.setActualName("李四");

        service.saveByAddEnum(AuditActor.of(9, "zhangsan"), "system:user:write", "李四", 7, audit);

        ArgumentCaptor<BizAuditEntity> entityCaptor = ArgumentCaptor.forClass(BizAuditEntity.class);
        verify(baseMapper).insert(entityCaptor.capture());
        assertTrue(entityCaptor.getValue().getComment().contains("账号: 'lisi'"));
        assertEquals(9, entityCaptor.getValue().getOperatorId());
        assertEquals("zhangsan", entityCaptor.getValue().getOperator());

        ArgumentCaptor<List<BizAuditFieldEntity>> fieldCaptor =
                ArgumentCaptor.forClass((Class<List<BizAuditFieldEntity>>) (Class<?>) List.class);
        verify(bizAuditFieldService).saveBatch(fieldCaptor.capture(), anyInt());
        assertTrue(fieldCaptor.getValue().stream()
                .anyMatch(field -> "账号".equals(field.getFieldName()) && "lisi".equals(field.getNewValue())));
    }
}
