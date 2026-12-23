package io.gitee.dqcer.mcdull.ticket.api.enums;

import io.gitee.dqcer.mcdull.framework.web.enums.IEnum;

/**
 * 评论可见范围（Ticket V2.2 第 11.1 节）。
 */
public enum CommentScopeEnum implements IEnum<String> {

    PUBLIC("PUBLIC", "公开评论"),

    INTERNAL("INTERNAL", "内部备注"),

    SYSTEM("SYSTEM", "系统自动记录");

    CommentScopeEnum(String code, String text) {
        this.init(code, text);
    }
}
