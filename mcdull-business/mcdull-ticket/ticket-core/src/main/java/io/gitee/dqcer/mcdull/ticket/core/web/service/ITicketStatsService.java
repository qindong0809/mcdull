package io.gitee.dqcer.mcdull.ticket.core.web.service;

import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketMySummaryVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketOverviewVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketTeamVO;

/**
 * 统计读模型服务（纯查询，不修改聚合根）。
 */
public interface ITicketStatsService {

    TicketOverviewVO overview();

    TicketTeamVO team();

    TicketMySummaryVO mySummary();
}
