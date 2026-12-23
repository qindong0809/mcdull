package io.gitee.dqcer.mcdull.ticket.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

import java.util.Map;

/**
 * 员工门户「我的申请」状态分布读模型。
 */
@Data
public class TicketMySummaryVO implements VO {

    private long total;

    private Map<String, Long> statusCounts;
}
