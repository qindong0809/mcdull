package io.gitee.dqcer.mcdull.ticket;

import io.gitee.dqcer.mcdull.assistant.api.EnableAssistantFeignClients;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.mysql.EnableDynamicDataSource;
import io.gitee.dqcer.mcdull.framework.web.EnableWebCore;
import io.gitee.dqcer.mcdull.system.starter.EnableSystemFeignClients;
import io.gitee.dqcer.mcdull.workflow.api.EnableWorkflowFeignClients;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Ticket 工单服务启动入口。
 */
@EnableWebCore
@MapperScan(basePackages = {GlobalConstant.MAPPER_PACKAGE, GlobalConstant.MAPPER_PACKAGE_DAO})
@EnableDynamicDataSource
@EnableSystemFeignClients
@EnableWorkflowFeignClients
@EnableAssistantFeignClients
@EnableConfigurationProperties
@ConfigurationPropertiesScan
@SpringBootApplication
public class TicketApplication {

    public static void main(String[] args) {
        SpringApplication.run(TicketApplication.class, args);
    }
}
