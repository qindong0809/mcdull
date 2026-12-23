package io.gitee.dqcer.mcdull.ticket.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 运营总览读模型（只读聚合，不对应单一聚合根）。
 */
@Data
public class TicketOverviewVO implements VO {

    private long total;

    private Map<String, Long> statusCounts;

    private Map<Integer, Long> priorityCounts;

    private Map<Integer, Long> serviceCounts;

    private long slaWarning;

    private long slaBreached;

    private List<TicketDailyCountVO> recentDaily;
}
