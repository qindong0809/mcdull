package io.gitee.dqcer.mcdull.assistant;

import io.gitee.dqcer.mcdull.framework.web.EnableWebCore;
import io.gitee.dqcer.mcdull.system.starter.EnableSystemFeignClients;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Assistant 生产 AI 助手服务启动入口（单栈 Spring AI，仅提供只读建议）。
 */
@EnableWebCore
@EnableSystemFeignClients
@EnableConfigurationProperties
@ConfigurationPropertiesScan
@SpringBootApplication
public class AssistantApplication {

    public static void main(String[] args) {
        SpringApplication.run(AssistantApplication.class, args);
    }
}
