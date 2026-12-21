package io.gitee.dqcer.mcdull.gateway.config;


import io.gitee.dqcer.mcdull.framework.base.constants.FilterOrderConstants;
import io.gitee.dqcer.mcdull.gateway.handler.ExceptionHandler;
import io.gitee.dqcer.mcdull.gateway.properties.GatewayProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import org.springframework.web.server.WebExceptionHandler;
import org.springframework.web.util.pattern.PathPatternParser;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;


/**
 * 网关配置
 *
 * @author dqcer
 * @since 2022/10/26
 */
@Configuration
@EnableConfigurationProperties(GatewayProperties.class)
public class GatewayConfiguration {

    private static final Logger log = LoggerFactory.getLogger(GatewayConfiguration.class);

    @Bean
    public WebExceptionHandler webExceptionHandler() {
        return new ExceptionHandler();
    }

    /**
     * 跨域处理
     *
     * 仅 local 启用：前端直连网关调试时由网关统一加 CORS 头；
     * 此时 system 服务的 CorsFilter 在 local 下已关闭（@Profile("!local")），避免响应出现重复头。
     * dev / test / prod 由 nginx 或下游服务处理，网关不介入。
     * 必须以最高优先级注册，先于SaTokenConfigure的鉴权过滤器执行，
     * 否则token失效时鉴权过滤器直接写出的异常响应将没有CORS头，导致浏览器拦截
     *
     * @return {@link CorsWebFilter}
     */
    @Bean
    @Profile("local")
    @Order(FilterOrderConstants.CORS)
    public CorsWebFilter corsWebFilter() {
        log.info("CorsWebFilter ...");
        UrlBasedCorsConfigurationSource configurationSource = new UrlBasedCorsConfigurationSource(new PathPatternParser());
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowCredentials(true);
        List<String> allowedOriginPatterns = new ArrayList<>();
        allowedOriginPatterns.add(CorsConfiguration.ALL);
        configuration.setAllowedOriginPatterns(allowedOriginPatterns);

        configuration.addAllowedHeader(CorsConfiguration.ALL);
        configuration.addAllowedMethod(CorsConfiguration.ALL);

        configurationSource.registerCorsConfiguration("/**", configuration);
        return new CorsWebFilter(configurationSource);
    }

    /**
     * 租户限流
     *
     * @return {@link KeyResolver}
     */
    @Bean
    public KeyResolver tenantKeyResolver() {
        return exchange -> {
            ServerHttpRequest request = exchange.getRequest();
            String tenantId = request.getHeaders().getFirst("tenant_id");
            return Mono.just(tenantId);
        };
    }

    /**
     * ip限流 config
     *
     * @return {@link KeyResolver}
     */
    @Primary
    @Bean
    public KeyResolver ipKeyResolver() {
        return exchange -> Mono.just(exchange.getRequest().getRemoteAddress().getHostName());
    }

    /**
     * api接口限流
     *
     * @return {@link KeyResolver}
     */
    @Bean
    public KeyResolver apiKeyResolver() {
        return exchange -> Mono.just(exchange.getRequest().getPath().value());
    }
}
