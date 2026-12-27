package io.gitee.dqcer.mcdull.ticket;

import io.gitee.dqcer.mcdull.assistant.api.constants.AssistantConstant;
import io.gitee.dqcer.mcdull.system.api.constants.SystemConstant;
import io.gitee.dqcer.mcdull.workflow.api.constants.WorkflowConstant;
import org.springframework.cloud.openfeign.EnableFeignClients;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 以远程方式接入 ticket 依赖的全部契约（system / workflow / assistant）。
 *
 * <p>必须在单个 {@code @EnableFeignClients} 中一次性声明所有扫描包：同一启动类上叠加多个
 * 携带 {@code @EnableFeignClients} 的组合注解时，Spring 的 {@code AnnotationMetadata}
 * 只会解析出其中一个 {@code basePackages}，其余契约的 Feign 代理不会被注册。</p>
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@EnableFeignClients(basePackages = {
        SystemConstant.CLIENT_BASE_PACKAGE,
        WorkflowConstant.CLIENT_BASE_PACKAGE,
        AssistantConstant.CLIENT_BASE_PACKAGE
})
public @interface EnableTicketFeignClients {
}
