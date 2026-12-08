package io.gitee.dqcer.mcdull.framework.flow;

import io.gitee.dqcer.mcdull.framework.flow.factory.ProcessFactory;
import io.gitee.dqcer.mcdull.framework.flow.node.Context;
import io.gitee.dqcer.mcdull.framework.flow.node.ProcessHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 流程编排骨架的行为回归。
 *
 * <p>登录走的是同一套 {@code ProcessFlow.run()}：节点顺序、异常委托、提前终止都是
 * "鉴权链路没有静默跳过某一步" 的保证。这里不启动 Spring 事务，只验证编排语义本身。
 */
class ProcessFlowTest {

    private ProcessFactory processFactory;
    private ProcessFlow processFlow;

    @BeforeEach
    void setUp() {
        processFactory = mock(ProcessFactory.class);
        processFlow = new ProcessFlow();
        ReflectionTestUtils.setField(processFlow, "processFactory", processFactory);
    }

    @Test
    @DisplayName("节点按注册顺序执行，鉴权链路不能跳步")
    void shouldExecuteNodesInRegisteredOrder() {
        ProcessHandler<Context> first = mockNode();
        ProcessHandler<Context> second = mockNode();
        ProcessHandler<Context> third = mockNode();
        when(processFactory.getProcessNodes("login")).thenReturn(List.of(first, second, third));
        Context context = context("login");

        processFlow.run(context);

        InOrder order = inOrder(first, second, third);
        order.verify(first).execute(context);
        order.verify(second).execute(context);
        order.verify(third).execute(context);
    }

    @Test
    @DisplayName("endNode 节点执行后流程提前终止，后续节点不再执行")
    void shouldStopAtEndNode() {
        ProcessHandler<Context> first = mockNode();
        ProcessHandler<Context> second = mockNode();
        when(first.endNode()).thenReturn(true);
        when(processFactory.getProcessNodes("login")).thenReturn(List.of(first, second));
        Context context = context("login");

        processFlow.run(context);

        verify(first).execute(context);
        verify(second, never()).execute(any());
    }

    @Test
    @DisplayName("子节点异常时委托父节点 catchException，并把异常继续向外抛出")
    void shouldDelegateExceptionToParentNode() {
        ProcessHandler<Context> parent = mockNode();
        ProcessHandler<Context> child = mockNode();
        when(child.extendParentNodeTryAttr()).thenReturn(true);
        RuntimeException boom = new RuntimeException("boom");
        doThrow(boom).when(child).execute(any());
        when(processFactory.getProcessNodes("login")).thenReturn(List.of(parent, child));
        Context context = context("login");

        RuntimeException thrown = assertThrows(RuntimeException.class, () -> processFlow.run(context));

        assertSame(boom, thrown);
        verify(parent).catchException(boom, context);
        verify(parent).finallyException(child, boom, context);
    }

    @Test
    @DisplayName("首节点异常时由自身处理，不误委托给父节点")
    void shouldDelegateToSelfOnFirstNodeFailure() {
        ProcessHandler<Context> first = mockNode();
        RuntimeException boom = new RuntimeException("boom");
        doThrow(boom).when(first).execute(any());
        when(processFactory.getProcessNodes("login")).thenReturn(List.of(first));
        Context context = context("login");

        assertThrows(RuntimeException.class, () -> processFlow.run(context));

        verify(first).catchException(boom, context);
        verify(first).finallyException(first, boom, context);
    }

    @Test
    @DisplayName("流程未配置节点时快速失败，不允许空跑")
    void shouldFailWhenNoNodesConfigured() {
        when(processFactory.getProcessNodes("missing")).thenReturn(null);

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                () -> processFlow.run(context("missing")));

        assertEquals("节点不存在", thrown.getMessage());
    }

    @SuppressWarnings("unchecked")
    private static ProcessHandler<Context> mockNode() {
        return mock(ProcessHandler.class);
    }

    private static Context context(String id) {
        return () -> id;
    }
}
