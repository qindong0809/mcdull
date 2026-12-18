package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import io.gitee.dqcer.mcdull.common.audit.AuditUtil;
import io.gitee.dqcer.mcdull.system.core.model.command.AuditActor;
import io.gitee.dqcer.mcdull.system.core.model.command.AuditRecord;
import io.gitee.dqcer.mcdull.system.core.model.entity.BizAuditEntity;
import io.gitee.dqcer.mcdull.system.core.model.enums.OperationTypeEnum;
import io.gitee.dqcer.mcdull.system.core.web.mapper.BizAuditMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.IBizAuditFieldService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BizAuditServiceImplTransactionTest {

    private BizAuditMapper baseMapper;
    private IBizAuditFieldService bizAuditFieldService;
    private PlatformTransactionManager transactionManager;
    private BizAuditWriter writerProxy;

    @BeforeEach
    void setUp() {
        baseMapper = mock(BizAuditMapper.class);
        bizAuditFieldService = mock(IBizAuditFieldService.class);

        BizAuditWriter target = new BizAuditWriter();
        ReflectionTestUtils.setField(target, "bizAuditMapper", baseMapper);
        ReflectionTestUtils.setField(target, "bizAuditFieldService", bizAuditFieldService);

        transactionManager = mock(PlatformTransactionManager.class);
        when(transactionManager.getTransaction(any())).thenReturn(mock(TransactionStatus.class));

        TransactionInterceptor interceptor =
                new TransactionInterceptor(transactionManager, new AnnotationTransactionAttributeSource());
        ProxyFactory factory = new ProxyFactory(target);
        factory.setProxyTargetClass(true);
        factory.addAdvice(interceptor);
        writerProxy = (BizAuditWriter) factory.getProxy();

        when(baseMapper.insert(any(BizAuditEntity.class))).thenAnswer(invocation -> {
            BizAuditEntity entity = invocation.getArgument(0);
            entity.setId(100);
            return 1;
        });
    }

    @Test
    @DisplayName("审计写入器经代理调用应开启并提交事务")
    void writerOpensTransaction() {
        writerProxy.write(record());

        verify(transactionManager).getTransaction(any());
        verify(transactionManager).commit(any());
    }

    @Test
    @DisplayName("审计明细写入失败时事务应回滚")
    void detailWriteFailureRollsBack() {
        doThrow(new RuntimeException("detail write failed"))
                .when(bizAuditFieldService).saveBatch(anyList(), anyInt());

        assertThrows(RuntimeException.class, () -> writerProxy.write(record()));

        verify(transactionManager).rollback(any());
        verify(transactionManager, never()).commit(any());
    }

    private AuditRecord record() {
        AuditUtil.FieldDiff diff = new AuditUtil.FieldDiff();
        diff.setFieldName("账号");
        diff.setAfterValue("lisi");
        diff.setSortOrder(1);
        return AuditRecord.builder()
                .applicationCode("system")
                .catalogCode("system:user:write")
                .operation(OperationTypeEnum.ADD)
                .bizIndex("李四")
                .bizId(7)
                .comment("新增")
                .actor(AuditActor.system())
                .operationTime(new Date())
                .diffList(java.util.List.of(diff))
                .build();
    }
}
