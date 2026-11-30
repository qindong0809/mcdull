package io.gitee.dqcer.mcdull.framework.feign.config;

import feign.Logger;
import feign.codec.ErrorDecoder;
import io.gitee.dqcer.mcdull.framework.feign.FeignErrorDecoder;
import io.gitee.dqcer.mcdull.framework.feign.FeignExceptionAdvice;
import io.gitee.dqcer.mcdull.framework.feign.context.FeignContextPropagationInterceptor;
import io.gitee.dqcer.mcdull.framework.feign.credential.InternalCredentialInterceptor;
import io.gitee.dqcer.mcdull.framework.spi.security.InternalCredentialProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/**
 * Feign 自动装配与全局配置。
 *
 * @author dqcer
 * @since 2022/06/12
 */
@AutoConfiguration
@Import(FeignExceptionAdvice.class)
public class FeignAutoConfiguration {

    @Value("${spring.profiles.active:prod}")
    private String activeProfile;

    /**
     * 上下文透传拦截器：优先从 {@code UserContextHolder} 提取会话，兜底透传 Web 请求头中的
     * {@code U_ID}、{@code T_ID} 与 {@code TraceId}。
     *
     * @return {@link FeignContextPropagationInterceptor}
     */
    @Bean
    @ConditionalOnMissingBean
    public FeignContextPropagationInterceptor feignContextPropagationInterceptor() {
        return new FeignContextPropagationInterceptor();
    }

    @Bean
    @ConditionalOnMissingBean
    public ErrorDecoder feignErrorDecoder() {
        return new FeignErrorDecoder();
    }

    /**
     * 内部调用凭证拦截器：仅在 {@code /inner} 路径上附加凭证。
     * <p>凭证类型由 {@code mcdull-framework-spi} 的 {@code InternalCredentialProvider} 抽象，
     * 本模块不依赖 Sa-Token；没有提供者时自动跳过。
     *
     * @param providerProvider 凭证提供者（可能为空）
     * @return {@link InternalCredentialInterceptor}
     */
    @Bean
    @ConditionalOnMissingBean
    public InternalCredentialInterceptor internalCredentialInterceptor(
            ObjectProvider<InternalCredentialProvider> providerProvider) {
        return new InternalCredentialInterceptor(
                () -> providerProvider.orderedStream().findFirst().orElse(null));
    }

    /**
     * 按环境动态控制日志级别：非生产环境打印 BASIC（请求方法、URL、耗时），生产环境仅记录 NONE
     */
    @Bean
    @ConditionalOnMissingBean
    public Logger.Level loggerLevel() {
        if ("prod".equalsIgnoreCase(activeProfile)) {
            return Logger.Level.NONE;
        }
        return Logger.Level.BASIC;
    }
}
