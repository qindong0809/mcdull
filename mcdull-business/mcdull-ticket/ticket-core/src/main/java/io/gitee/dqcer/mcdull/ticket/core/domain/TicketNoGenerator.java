package io.gitee.dqcer.mcdull.ticket.core.domain;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 工单编号生成器（Ticket V2.2 第 5.2 节）。
 *
 * <p>格式 TK-YYYYMMDD-XXXXXXXX，不依赖数据库自增 ID；并发与跨节点由
 * tk_ticket_seq 按 (tenant_id, seq_date) 原子递增提供序列号。</p>
 */
public final class TicketNoGenerator {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String PREFIX = "TK-";

    private TicketNoGenerator() {
    }

    public static String seqDate(LocalDate date) {
        return DATE_FORMAT.format(date);
    }

    public static String generate(LocalDate date, long sequence) {
        return PREFIX + seqDate(date) + "-" + String.format("%08d", sequence);
    }
}
