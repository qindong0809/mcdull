package io.gitee.dqcer.mcdull.assistant.api;

import io.gitee.dqcer.mcdull.assistant.api.constants.AssistantConstant;
import org.springframework.cloud.openfeign.EnableFeignClients;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 以远程方式接入 assistant 契约（消费方启动类显式声明）。
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@EnableFeignClients(basePackages = AssistantConstant.CLIENT_BASE_PACKAGE)
public @interface EnableAssistantFeignClients {
}
