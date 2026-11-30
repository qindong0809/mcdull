package io.gitee.dqcer.mcdull.framework.mysql.properties;

import org.springframework.util.StringUtils;

import java.util.Arrays;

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
        if (!StringUtils.hasText(properties.getAllow())) {
            throw new IllegalStateException(
                    "mcdull.datasource.druid-console.allow 必填：开启控制台不允许不限来源（历史默认值 \"\" 已废弃）");
        }
        if (isProd(profiles) && !properties.isAllowInProd()) {
            throw new IllegalStateException(
                    "生产环境禁止开启 Druid 控制台；确需开启请显式设置 "
                            + "mcdull.datasource.druid-console.allow-in-prod=true 并限制 allow 来源");
        }
    }

    /**
     * 是否生产环境。
     *
     * @param profiles 激活的 profile
     * @return true 表示生产
     */
    public static boolean isProd(String... profiles) {
        if (profiles == null) {
            return false;
        }
        return Arrays.stream(profiles)
                .filter(StringUtils::hasText)
                .map(String::trim)
                .anyMatch(profile -> Arrays.stream(PROD_PROFILES)
                        .anyMatch(prod -> prod.equalsIgnoreCase(profile)));
    }
}
