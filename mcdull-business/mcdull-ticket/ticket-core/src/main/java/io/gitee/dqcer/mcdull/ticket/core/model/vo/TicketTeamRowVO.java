package io.gitee.dqcer.mcdull.ticket.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

/**
 * 团队运营统计行（在途 = 非终态；超期口径复用 SLA 监控）。
 */
@Data
public class TicketTeamRowVO implements VO {

    private Integer groupId;

    private Integer assigneeId;

    private long total;

    private long active;

    private long breached;
}
