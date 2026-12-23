package io.gitee.dqcer.mcdull.ticket.core.web.service.impl;

import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketMySummaryVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketOverviewVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketSlaMonitorVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketTeamRowVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketTeamVO;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 统计读模型聚合口径测试（只读，不依赖数据库）。
 */
class TicketStatsServiceImplTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 23);
    private final TicketStatsServiceImpl service = new TicketStatsServiceImpl();

    @Test
    void overviewCountsStatusesPrioritiesSlaAndDailyWindow() {
        TicketEntity a = ticket(1, "IN_PROGRESS", 1, 1000, 100, 11, 0);
        TicketEntity b = ticket(2, "CLOSED", 2, 1000, 100, 12, 0);
        TicketEntity c = ticket(3, "PENDING_ACCEPTANCE", 1, 2000, 200, 11, 30);
        TicketSlaMonitorVO breached = new TicketSlaMonitorVO();
        breached.setTicketId(1);
        breached.setSlaStatus("BREACHED");
        TicketSlaMonitorVO warning = new TicketSlaMonitorVO();
        warning.setTicketId(3);
        warning.setSlaStatus("WARNING");

        TicketOverviewVO vo = service.buildOverview(List.of(a, b, c), List.of(breached, warning), TODAY);

        assertEquals(3L, vo.getTotal());
        assertEquals(1L, vo.getStatusCounts().get("IN_PROGRESS"));
        assertEquals(1L, vo.getStatusCounts().get("CLOSED"));
        assertEquals(2L, vo.getPriorityCounts().get(1));
        assertEquals(2L, vo.getServiceCounts().get(1000));
        assertEquals(1L, vo.getSlaBreached());
        assertEquals(1L, vo.getSlaWarning());
        assertEquals(7, vo.getRecentDaily().size());
        assertEquals("12-23", vo.getRecentDaily().get(6).getDate());
        assertEquals(2L, vo.getRecentDaily().get(6).getCreated());
        assertEquals(1L, vo.getRecentDaily().get(6).getClosed());
    }

    @Test
    void teamAggregatesActiveAndBreachedAndSortsByActive() {
        TicketEntity a = ticket(1, "IN_PROGRESS", 1, 1000, 100, 11, 0);
        TicketEntity b = ticket(2, "CLOSED", 1, 1000, 100, 11, 0);
        TicketEntity c = ticket(3, "SUSPENDED", 2, 2000, 200, 12, 0);

        TicketTeamVO vo = service.buildTeam(List.of(a, b, c), Set.of(1, 3));

        assertEquals(2, vo.getByGroup().size());
        TicketTeamRowVO topGroup = vo.getByGroup().get(0);
        assertEquals(100, topGroup.getGroupId());
        assertEquals(2L, topGroup.getTotal());
        assertEquals(1L, topGroup.getActive());
        assertEquals(1L, topGroup.getBreached());
        assertEquals(2, vo.getByAssignee().size());
        assertEquals(11, vo.getByAssignee().get(0).getAssigneeId());
    }

    @Test
    void mySummaryOnlyCountsRequester() {
        TicketEntity mine = ticket(1, "IN_PROGRESS", 1, 1000, 100, 11, 0);
        TicketEntity other = ticket(2, "CLOSED", 1, 1000, 100, 99, 0);

        TicketMySummaryVO vo = service.buildMySummary(List.of(mine, other), 11);

        assertEquals(1L, vo.getTotal());
        assertEquals(1L, vo.getStatusCounts().get("IN_PROGRESS"));
        assertEquals(0L, vo.getStatusCounts().get("CLOSED"));
    }

    private TicketEntity ticket(Integer id, String status, Integer priority, Integer serviceId,
                                Integer groupId, Integer requesterId, Integer assigneeId,
                                int createdDaysAgo) {
        TicketEntity entity = new TicketEntity();
        entity.setId(id);
        entity.setStatus(status);
        entity.setPriority(priority);
        entity.setServiceId(serviceId);
        entity.setAssigneeGroupId(groupId);
        entity.setRequesterId(requesterId);
        entity.setAssigneeId(assigneeId);
        entity.setCreatedTime(Date.from(TODAY.minusDays(createdDaysAgo).atTime(LocalTime.NOON)
                .atZone(ZoneId.systemDefault()).toInstant()));
        if ("CLOSED".equals(status)) {
            entity.setClosedAt(LocalDateTime.of(TODAY, LocalTime.NOON));
        }
        return entity;
    }

    private TicketEntity ticket(Integer id, String status, Integer priority, Integer serviceId,
                                Integer groupId, Integer requesterId, int createdDaysAgo) {
        return ticket(id, status, priority, serviceId, groupId, requesterId, requesterId, createdDaysAgo);
    }
}
