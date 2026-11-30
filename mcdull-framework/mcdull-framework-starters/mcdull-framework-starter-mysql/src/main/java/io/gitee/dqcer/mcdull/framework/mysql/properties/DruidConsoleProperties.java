package io.gitee.dqcer.mcdull.framework.mysql.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Druid 监控控制台配置。
 *
 * <p>控制台默认不注册：默认配置下 {@code /druid/*} 直接 404。开启时必须同时满足
 * "非空登录密码 + 明确的来源白名单"，生产环境还需显式 {@code allow-in-prod=true}。
 *
 * @author dqcer
 */
@Data
@ConfigurationProperties(prefix = "mcdull.datasource.druid-console")
public class DruidConsoleProperties {

    /** 是否注册监控控制台，默认关闭 */
    private boolean enabled = false;

    /** 允许访问的来源，逗号分隔；不允许为空（空值等价于不限来源） */
    private String allow = "127.0.0.1";

    /** 控制台登录用户名 */
    private String loginUser = "druid";

    /** 控制台登录密码，开启时必填 */
    private String loginPassword;

    /** 生产环境是否允许开启，默认不允许 */
    private boolean allowInProd = false;
}
