package io.gitee.dqcer.mcdull.framework.mysql.properties;

import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.Locale;

/**
 * Druid 控制台的启动期守卫。
 *
 * <p>把校验逻辑与 Servlet 注册拆开，既能在装配前失败，也能被单元测试直接覆盖。
 *
 * @author dqcer
 */
public final class DruidConsoleGuard {

    private static final String[] PROD_PROFILES = {"prod", "production"};

    private DruidConsoleGuard() {
    }

    /**
     * 校验控制台配置；未开启时直接返回。
     *
     * @param properties 控制台配置
     * @param profiles   当前激活的 profile
     * @throws IllegalStateException 配置不安全时抛出，阻断启动
     */
    public static void validate(DruidConsoleProperties properties, String... profiles) {
        if (properties == null || !properties.isEnabled()) {
            return;
        }
        if (!StringUtils.hasText(properties.getLoginPassword())) {
            throw new IllegalStateException(
                    "mcdull.datasource.druid-console.login-password 必填：开启控制台不允许空密码");
        }
        String allow = properties.getAllow();
        if (!StringUtils.hasText(allow) || isUnrestricted(allow)) {
            throw new IllegalStateException(
                    "mcdull.datasource.druid-console.allow 必须是明确的来源白名单，"
                            + "不允许空值或 0.0.0.0/0、* 等不限来源（当前值=" + allow + "）");
        }
        if (isProd(profiles) && !properties.isAllowInProd()) {
            throw new IllegalStateException(
                    "生产环境禁止开启 Druid 控制台；确需开启请显式设置 "
                            + "mcdull.datasource.druid-console.allow-in-prod=true 并限制 allow 来源");
        }
    }

    /**
     * allow 中是否含实质不限来源的条目；Druid 会把这些值解析为允许任意 IP。
     */
    private static boolean isUnrestricted(String allow) {
        return Arrays.stream(allow.split(","))
                .map(String::trim)
                .anyMatch(value -> "*".equals(value) || "0.0.0.0/0".equals(value) || "::/0".equals(value));
    }

    /**
     * 是否生产环境。前缀匹配以覆盖 prod-cn 等自定义变体。
     */
    public static boolean isProd(String... profiles) {
        if (profiles == null) {
            return false;
        }
        return Arrays.stream(profiles)
                .filter(value -> value != null && !value.isBlank())
                .map(value -> value.trim().toLowerCase(Locale.ROOT))
                .anyMatch(value -> Arrays.stream(PROD_PROFILES).anyMatch(value::startsWith));
    }
}
