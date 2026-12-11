package io.gitee.dqcer.mcdull.common.audit;

/**
 * 审计字段的展示形态。
 *
 * <p>描述"值以什么形状呈现给人看"，而非"值具体是什么选项"。与前端控件类型解耦：
 * common 不认识 {@code FormItemControlTypeEnum} 等业务契约枚举，避免反向依赖。</p>
 *
 * @author dqcer
 */
public enum AuditValueKind {

    /** 标量：简单值，日期按 {@link AuditDescription#datePattern()} 格式化 */
    SCALAR,

    /** 下拉多选：集合元素取 {@link AuditDescription#itemLabelField()} 或元素本身，逗号连接 */
    MULTI_SELECT,

    /** 表格：行集合，每行渲染为 {@code key=value}，行间以分号分隔 */
    TABLE,

    /** 树形：按约定 {@code children} 字段递归展开为 {@code 父 / 子 / 孙} 路径 */
    TREE
}
