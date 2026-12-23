package io.gitee.dqcer.mcdull.ticket.api.enums;

import io.gitee.dqcer.mcdull.framework.web.enums.IEnum;

/**
 * 工单优先级（Ticket V2.2 第 5.3 节）。
 */
public enum TicketPriorityEnum implements IEnum<Integer> {

    P1_URGENT(1, "P1 紧急"),

    P2_HIGH(2, "P2 高"),

    P3_NORMAL(3, "P3 普通"),

    P4_LOW(4, "P4 低");

    TicketPriorityEnum(Integer code, String text) {
        this.init(code, text);
    }
}
