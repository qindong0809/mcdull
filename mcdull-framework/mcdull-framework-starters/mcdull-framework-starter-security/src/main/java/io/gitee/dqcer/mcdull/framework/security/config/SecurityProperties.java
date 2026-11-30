package io.gitee.dqcer.mcdull.framework.security.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * starter-security 自有配置，对应 {@code mcdull.security.*}。
 *
 * <p>只承接"额外放行"这一类**运维开关**，不放任何口令/密钥语义
 * （口令相关配置归业务侧 {@code mcdull.security.password}）。
 *
 * @author dqcer
 */
@ConfigurationProperties(prefix = "mcdull.security")
public class SecurityProperties {

    /**
     * 额外放行路径：同时跳过 Same-Token 校验与登录态校验。
     * <p>用于本地调试基础设施面板（如 {@code /druid/**}）。
     * 默认空 —— 正式环境不应配置任何条目。
     */
    private List<String> permitPaths = new ArrayList<>();

    public List<String> getPermitPaths() {
        return permitPaths;
    }

    public void setPermitPaths(List<String> permitPaths) {
        this.permitPaths = permitPaths == null ? new ArrayList<>() : permitPaths;
    }
}
