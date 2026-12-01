package io.gitee.dqcer.mcdull.framework.security.config;

import cn.hutool.core.collection.CollUtil;

import java.util.Arrays;
import java.util.Locale;

/**
 * permit-paths 的启动期守卫。
 *
 * <p>该配置会同时跳过 Same-Token 与登录态校验，生产环境配置任何条目都等于
 * 开了一个全局鉴权旁路，因此与 Druid 控制台一样采用 fail-fast。
 */
public final class PermitPathsGuard {

    private static final String[] PROD_PROFILES = {"prod", "production"};

    private PermitPathsGuard() {
    }

    /**
     * 校验放行路径配置；未配置任何条目时直接返回。
     *
     * @param properties 安全配置
     * @param profiles   当前激活的 profile
     * @throws IllegalStateException 生产环境配置了放行路径时阻断启动
     */
    public static void validate(SecurityProperties properties, String... profiles) {
        if (properties == null || CollUtil.isEmpty(properties.getPermitPaths())) {
            return;
        }
        if (isProd(profiles)) {
            throw new IllegalStateException(
                    "生产环境禁止配置 mcdull.security.permit-paths：该配置会同时跳过 "
                            + "Same-Token 与登录态校验，当前值=" + properties.getPermitPaths());
        }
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
