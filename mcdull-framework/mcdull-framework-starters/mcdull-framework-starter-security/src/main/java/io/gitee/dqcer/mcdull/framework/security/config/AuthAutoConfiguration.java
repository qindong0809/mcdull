package io.gitee.dqcer.mcdull.framework.security.config;

import cn.dev33.satoken.same.SaSameUtil;
import cn.dev33.satoken.stp.StpInterface;
import io.gitee.dqcer.mcdull.framework.base.constants.FilterOrderConstants;
import io.gitee.dqcer.mcdull.framework.security.AnnotationAuthConfig;
import io.gitee.dqcer.mcdull.framework.security.RemoteUserDetailsService;
import io.gitee.dqcer.mcdull.framework.security.advice.SaTokenExceptionAdvice;
import io.gitee.dqcer.mcdull.framework.security.aspect.AuditAspect;
import io.gitee.dqcer.mcdull.framework.security.credential.SaTokenInternalCredentialProvider;
import io.gitee.dqcer.mcdull.framework.security.filter.AuthSessionFilter;
import io.gitee.dqcer.mcdull.framework.spi.permission.UserPermissionResolver;
import io.gitee.dqcer.mcdull.framework.spi.security.InternalCredentialProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * 鉴权能力自动装配。
 * <p>
 * starter-web 不再传递依赖本模块，因此装配入口是 {@code AutoConfiguration.imports}：
 * 只要把 starter-security 放到 classpath 就完成鉴权接入，无需消费方手工 {@code @Import}。
 *
 * @author dqcer
 * @since 2026/11/19
 */
@AutoConfiguration
@Import({SaTokenExceptionAdvice.class, AnnotationAuthConfig.class})
public class AuthAutoConfiguration {

    /**
     * 权限码写入会话的切面，{@code @SaCheckEL} 由 sa-token-spring-el 自行织入
     */
    @Bean
    public AuditAspect auditAspect() {
        return new AuditAspect();
    }

    /**
     * 通用远程权限数据源，业务服务自带本地 StpInterface 时让位。
     * 未配置 UserPermissionResolver 时仍注册一个 NOOP 数据源，避免鉴权时找不到 Bean。
     */
    @Bean
    @ConditionalOnMissingBean(StpInterface.class)
    public StpInterface remoteStpInterface(ObjectProvider<UserPermissionResolver> resolverProvider) {
        UserPermissionResolver resolver = resolverProvider.orderedStream().findFirst()
                .orElse(UserPermissionResolver.NOOP);
        return new RemoteUserDetailsService(resolver);
    }

    /**
     * 会话解析过滤器依赖 servlet，非 web 应用（如网关）不注册
     */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    static class AuthSessionFilterConfiguration {

        @Bean
        public FilterRegistrationBean<AuthSessionFilter> authSessionFilterRegistrationBean(
                GatewayProperties gatewayProperties,
                SecurityProperties securityProperties,
                SaTokenExceptionAdvice saTokenExceptionAdvice) {
            FilterRegistrationBean<AuthSessionFilter> registrationBean = new FilterRegistrationBean<>();
            registrationBean.setFilter(new AuthSessionFilter(
                    gatewayProperties, securityProperties, saTokenExceptionAdvice));
            // 晚于 REQUEST_CONTEXT：需要它先建好 UnifySession 再回填登录态
            registrationBean.setOrder(FilterOrderConstants.AUTH_SESSION);
            registrationBean.setEnabled(true);
            registrationBean.addUrlPatterns("/*");
            return registrationBean;
        }
    }

    /**
     * 内部调用凭证：把 Same-Token 以 {@link InternalCredentialProvider} 暴露给传输层。
     * <p>本模块不认识 Feign / RestTemplate；消费方（如 starter-feign）按自己的协议取用。
     * 与接收方 {@link AuthSessionFilter} 的校验开关共用 {@code mcdull.gateway.same-token-enabled}：
     * 本地直连调试关闭校验时，也不会再对外注入凭证。
     */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "mcdull.gateway", name = "same-token-enabled",
            havingValue = "true", matchIfMissing = true)
    static class InternalCredentialConfiguration {

        @Bean
        @ConditionalOnMissingBean(InternalCredentialProvider.class)
        public InternalCredentialProvider internalCredentialProvider(GatewayProperties gatewayProperties) {
            return new SaTokenInternalCredentialProvider(
                    gatewayProperties.isSameTokenEnabled(), SaSameUtil::getToken);
        }
    }
}
