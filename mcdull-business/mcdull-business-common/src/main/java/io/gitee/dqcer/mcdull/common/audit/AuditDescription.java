package io.gitee.dqcer.mcdull.common.audit;

import cn.hutool.core.date.DatePattern;

import java.lang.annotation.*;


/**
 * Audit Log field
 * @author dqcer
 * @since 2023/06/14
 */
@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AuditDescription {

    String label ();

    String[] tagCharacter() default {"\"", "\""};

    String to () default "更新为";

    int sort() default 0;

    String datePattern() default DatePattern.NORM_DATETIME_PATTERN;

    /** 展示形态：决定值如何渲染成审计文本 */
    AuditValueKind kind() default AuditValueKind.SCALAR;

    /**
     * 集合/树节点中作为显示名的字段名。
     * 为空时取元素本身（适用于 List&lt;String&gt; 等标量集合）。
     */
    String itemLabelField() default "";
}
