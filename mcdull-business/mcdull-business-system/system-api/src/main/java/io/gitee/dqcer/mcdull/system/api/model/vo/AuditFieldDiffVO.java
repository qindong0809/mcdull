package io.gitee.dqcer.mcdull.system.api.model.vo;

import lombok.Getter;
import lombok.Setter;

/**
 * 审计字段差异 VO（契约层轻量表示）。
 *
 * <p>刻意不复用 common.audit.AuditUtil.FieldDiff——契约层不能依赖 business-common，
 * 且 FieldDiff 携带注解引用，跨服务反序列化后无意义。这里只保留三元组。</p>
 *
 * @author dqcer
 */
@Setter
@Getter
public class AuditFieldDiffVO {

    /** 字段中文名 */
    private String fieldName;

    /** 变更前值 */
    private String beforeValue;

    /** 变更后值 */
    private String afterValue;
}
