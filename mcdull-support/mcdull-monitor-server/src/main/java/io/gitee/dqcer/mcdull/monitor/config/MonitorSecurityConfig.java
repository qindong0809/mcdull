package io.gitee.dqcer.mcdull.monitor.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

/**
 * 监控平台安全配置。
 *
 * <p>监控平面为独立信任域，凭据由环境变量注入且缺失即启动失败，
 * 与项目其他组件的 fail-closed 风格保持一致。
 */
@Configuration
@EnableWebSecurity
public class MonitorSecurityConfig {

    @Value("${mcdull.monitor.user:admin}")
    private String user;

    @Value("${mcdull.monitor.password}")
    private String password;

    @Bean
    public InMemoryUserDetailsManager userDetailsService() {
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("mcdull.monitor.password must be set (MONITOR_SECURITY_PASSWORD)");
        }
        if (password.length() < 12) {
            throw new IllegalStateException("mcdull.monitor.password must be at least 12 characters");
        }
        // monitor 为独立支撑模块，不引入 framework-api-security；凭据只从环境变量注入，
        // 且仅存在于内存，使用 {noop} 避免额外依赖。生产应配合内网绑定与 HTTPS。
        UserDetails details = User.withUsername(user)
                .password("{noop}" + password)
                .roles("MONITOR")
                .build();
        return new InMemoryUserDetailsManager(details);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/favicon.ico", "/assets/**", "/error", "/actuator/health").permitAll()
                .anyRequest().authenticated())
            .formLogin(form -> form.defaultSuccessUrl("/", true))
            .logout(Customizer.withDefaults())
            // 浏览器 UI 使用表单登录；SBA Client 注册使用 HTTP Basic
            .httpBasic(Customizer.withDefaults())
            // 仅放行 Client 注册端点；UI 其他写操作仍受 CSRF 保护，SSE GET 默认不校验
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/instances")
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse()));
        return http.build();
    }
}
