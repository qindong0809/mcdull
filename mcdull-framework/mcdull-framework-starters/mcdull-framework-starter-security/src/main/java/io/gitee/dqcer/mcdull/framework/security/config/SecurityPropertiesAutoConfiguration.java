package io.gitee.dqcer.mcdull.framework.security.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.env.Environment;

/**
 * 注册 starter-security 自有的配置属性，并在装配期校验放行路径。
 *
 * <p>守卫放在此处而非 Filter 注册处：本类无条件加载，网关（WebFlux）同样受保护。
 *
 * @author dqcer
 */
@AutoConfiguration
@EnableConfigurationProperties({GatewayProperties.class, SecurityProperties.class})
public class SecurityPropertiesAutoConfiguration {

    public SecurityPropertiesAutoConfiguration(SecurityProperties securityProperties, Environment environment) {
        PermitPathsGuard.validate(securityProperties, environment.getActiveProfiles());
    }
}
