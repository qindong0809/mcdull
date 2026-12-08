package io.gitee.dqcer.mcdull.system.api.model.enums;


import lombok.Getter;

/**
 * 性别枚举（共享给业务模块）
 * <p>
 * 契约包只描述数据形状，不实现 starter-web 的 IEnum：IEnum 的 code/text 存在静态字典池里、
 * getText 还要经容器取 i18n，那是展示层能力。facade 只保留自身字段，字典能力留给实现方。
 * 静态 getByCode(Class, code) 用于适配框架 {@code @EnumsIntValid} 校验器。
 */
@Getter
public enum GenderEnum {

    /**
     * 0 未知
     */
    UNKNOWN(0, "未知"),

    /**
     * 男 1 奇数为阳
     */
    MAN(1, "男"),

    /**
     * 女 2 偶数为阴
     */
    WOMAN(2, "女");


    private final Integer code;

    private final String text;

    GenderEnum(Integer code, String text) {
        this.code = code;
        this.text = text;
    }

    /**
     * 供 @EnumsIntValid 反射调用，第二个参数必须是 code。
     *
     * @param clazz 枚举类型，仅用于保持统一的反射签名
     * @param code  编码
     * @return 匹配的枚举，未匹配返回 null
     */
    public static GenderEnum getByCode(Class<? extends GenderEnum> clazz, Integer code) {
        for (GenderEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

    /**
     * 按 code 取展示文本，取不到返回 null
     *
     * @param code 编码
     * @return {@link String}
     */
    public static String textOf(Integer code) {
        GenderEnum item = getByCode(GenderEnum.class, code);
        return item == null ? null : item.getText();
    }
}
