package io.gitee.dqcer.mcdull.workflow.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

/**
 * 回调专用 RestTemplate：@LoadBalanced 使其经 TagLoadBalancer 做染色路由。
 * 装配在 bootstrap，core 只声明 RestTemplate 类型依赖。
 *
 * @author dqcer
 */
@Configuration
public class CallbackRestTemplateConfig {

    @Bean
    @LoadBalanced
    public RestTemplate callbackRestTemplate() {
        return new RestTemplate();
    }
}
