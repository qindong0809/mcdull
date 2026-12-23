package io.gitee.dqcer.mcdull.ticket.api.enums;

import io.gitee.dqcer.mcdull.framework.web.enums.IEnum;

/**
 * 工单状态（Ticket V2.2 第 5.4 节）。
 *
 * <p>状态由 Ticket 自身状态机管理，前端不得直接修改；所有变更必须经业务命令完成。</p>
 */
public enum TicketStatusEnum implements IEnum<String> {

    PENDING_APPROVAL("PENDING_APPROVAL", "待审批"),

    PENDING_ACCEPTANCE("PENDING_ACCEPTANCE", "待受理"),

    PENDING_ASSIGNMENT("PENDING_ASSIGNMENT", "待分派"),

    IN_PROGRESS("IN_PROGRESS", "处理中"),

    SUSPENDED("SUSPENDED", "挂起"),

    PENDING_CONFIRMATION("PENDING_CONFIRMATION", "待确认"),

    CLOSED("CLOSED", "已关闭"),

    REJECTED("REJECTED", "已拒绝"),

    WITHDRAWN("WITHDRAWN", "已撤回");

    TicketStatusEnum(String code, String text) {
        this.init(code, text);
    }

    public static TicketStatusEnum of(String code) {
        for (TicketStatusEnum value : values()) {
            if (value.getCode().equals(code)) {
                return value;
            }
        }
        return null;
    }
}
