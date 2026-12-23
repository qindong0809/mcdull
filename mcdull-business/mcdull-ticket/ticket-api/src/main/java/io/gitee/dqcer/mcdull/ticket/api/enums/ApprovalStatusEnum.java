package io.gitee.dqcer.mcdull.ticket.api.enums;

import io.gitee.dqcer.mcdull.framework.web.enums.IEnum;

/**
 * 审批状态（Warm Flow 仅审批，Ticket 关联展示）。
 */
public enum ApprovalStatusEnum implements IEnum<String> {

    NOT_REQUIRED("NOT_REQUIRED", "无需审批"),

    PENDING("PENDING", "审批中"),

    APPROVED("APPROVED", "审批通过"),

    REJECTED("REJECTED", "审批驳回"),

    CANCELLED("CANCELLED", "审批取消");

    ApprovalStatusEnum(String code, String text) {
        this.init(code, text);
    }
}
