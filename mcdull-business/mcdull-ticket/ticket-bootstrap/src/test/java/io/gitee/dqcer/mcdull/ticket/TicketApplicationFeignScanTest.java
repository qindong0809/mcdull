package io.gitee.dqcer.mcdull.ticket;

import io.gitee.dqcer.mcdull.assistant.api.constants.AssistantConstant;
import io.gitee.dqcer.mcdull.system.api.constants.SystemConstant;
import io.gitee.dqcer.mcdull.workflow.api.constants.WorkflowConstant;
import org.junit.jupiter.api.Test;
import org.springframework.core.type.AnnotationMetadata;

import java.util.Arrays;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 防止启动类上叠加多个携带 {@code @EnableFeignClients} 的组合注解。
 *
 * <p>Spring 的 {@code AnnotationMetadata.getAnnotationAttributes} 只会解析出其中一个
 * {@code basePackages}，其余契约的 Feign 代理不会被注册，导致启动期 bean 注入失败。</p>
 */
class TicketApplicationFeignScanTest {

    private static final String ENABLE_FEIGN_CLIENTS =
            "org.springframework.cloud.openfeign.EnableFeignClients";

    @Test
    void allRemoteContractsAreScanned() {
        Map<String, Object> attrs = AnnotationMetadata.introspect(TicketApplication.class)
                .getAnnotationAttributes(ENABLE_FEIGN_CLIENTS);
        assertNotNull(attrs, "TicketApplication 必须声明 @EnableFeignClients");

        String[] packages = (String[]) attrs.get("basePackages");
        assertNotNull(packages);
        assertEquals(3, packages.length,
                "须在单个 @EnableFeignClients 中一次性声明全部契约包，叠加多个组合注解会静默漏扫");
        assertTrue(Arrays.asList(packages).contains(SystemConstant.CLIENT_BASE_PACKAGE));
        assertTrue(Arrays.asList(packages).contains(WorkflowConstant.CLIENT_BASE_PACKAGE));
        assertTrue(Arrays.asList(packages).contains(AssistantConstant.CLIENT_BASE_PACKAGE));
    }
}
