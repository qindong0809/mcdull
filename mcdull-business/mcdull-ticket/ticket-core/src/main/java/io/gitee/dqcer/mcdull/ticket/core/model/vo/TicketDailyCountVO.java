package io.gitee.dqcer.mcdull.ticket.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

/**
 * 单日新增与关闭工单计数。
 */
@Data
public class TicketDailyCountVO implements VO {

    private String date;

    private long created;

    private long closed;
}
