package io.gitee.dqcer.mcdull.ticket.api.enums;

import io.gitee.dqcer.mcdull.framework.web.enums.IEnum;

/**
 * SLA 运行状态（Ticket V2.2 第 9.4 节）。
 */
public enum SlaStatusEnum implements IEnum<String> {

    NORMAL("NORMAL", "正常"),

    WARNING("WARNING", "即将超时"),

    BREACHED("BREACHED", "已超时"),

    PAUSED("PAUSED", "暂停"),

    COMPLETED("COMPLETED", "已完成");

    SlaStatusEnum(String code, String text) {
        this.init(code, text);
    }
}
