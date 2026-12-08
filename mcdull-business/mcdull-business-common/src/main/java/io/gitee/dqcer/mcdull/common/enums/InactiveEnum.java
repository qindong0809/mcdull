package io.gitee.dqcer.mcdull.common.enums;

import io.gitee.dqcer.mcdull.framework.web.enums.IEnum;

/**
 * 是否失活字典（跨业务共享取值）。
 *
 * <p>从 {@code framework-api-web} 迁入业务公共层：失活状态是业务取值，
 * 会随业务演进变化，不属于框架稳定契约。旧类保留为 {@code @Deprecated} 兼容壳。
 *
 * @author dqcer
 * @since 2024/01/29
 */
public enum InactiveEnum implements IEnum<Boolean> {

    TRUE(true, "已失活"),

    FALSE(false, "正常");

    InactiveEnum(Boolean code, String text) {
        this.init(code, text);
    }
}
