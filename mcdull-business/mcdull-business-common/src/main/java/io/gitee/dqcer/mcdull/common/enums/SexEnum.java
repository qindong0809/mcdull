package io.gitee.dqcer.mcdull.common.enums;

import io.gitee.dqcer.mcdull.framework.web.enums.IEnum;

/**
 * 性别枚举（跨业务共享取值）。
 *
 * <p>从 {@code framework-api-web} 迁入业务公共层：性别取值属于业务字典，
 * 不是框架技术契约。旧类保留为 {@code @Deprecated} 兼容壳。
 *
 * @author dqcer
 * @since 2022/07/26
 */
public enum SexEnum implements IEnum<Integer> {

    UNKNOWN(0, "未知"),
    MALE(1, "男"),
    FEMALE(2, "女"),
    UNSPECIFIED(9, "未说明");

    SexEnum(Integer code, String text) {
        this.init(code, text);
    }

    public static SexEnum toEnum(int code) {
        SexEnum sexEnum;
        switch (code) {
            case 0:
                sexEnum = SexEnum.UNKNOWN;
                break;
            case 1:
                sexEnum = SexEnum.MALE;
                break;
            case 2:
                sexEnum = SexEnum.FEMALE;
                break;
            case 9:
                sexEnum = SexEnum.UNSPECIFIED;
                break;
            default:
                throw new IllegalArgumentException("invalid value , only [0, 1, 2, 9] is allowed");
        }
        return sexEnum;
    }
}
