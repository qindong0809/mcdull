package io.gitee.dqcer.mcdull.ticket.core.web.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.ticket.api.enums.SlaStatusEnum;
import io.gitee.dqcer.mcdull.ticket.api.enums.TicketStatusEnum;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketDailyCountVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketMySummaryVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketOverviewVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketSlaMonitorVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketTeamRowVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketTeamVO;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.service.ITicketSlaService;
import io.gitee.dqcer.mcdull.ticket.core.web.service.ITicketStatsService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 统计读模型实现。
 *
 * <p>展示逻辑归属接口层读模型：一次查出租户工单在内存聚合，不写进领域服务、不绑定 SQL 方言；
 * SLA 预警/超期口径直接复用监控服务，避免口径漂移。只读，无事务。</p>
 */
@Service
public class TicketStatsServiceImpl implements ITicketStatsService {

    private static final Set<String> TERMINAL_STATUSES = Set.of(
            TicketStatusEnum.CLOSED.getCode(), TicketStatusEnum.REJECTED.getCode(), TicketStatusEnum.WITHDRAWN.getCode());
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("MM-dd");
    private static final int DAILY_WINDOW_DAYS = 7;

    @Resource
    private TicketMapper ticketMapper;

    @Resource
    private ITicketSlaService slaService;

    @Override
    public TicketOverviewVO overview() {
        return buildOverview(loadTenantTickets(), slaService.monitor(), LocalDate.now());
    }

    @Override
    public TicketTeamVO team() {
        Set<Integer> breachedTicketIds = slaService.monitor().stream()
                .filter(v -> SlaStatusEnum.BREACHED.getCode().equals(v.getSlaStatus()))
                .map(TicketSlaMonitorVO::getTicketId)
                .collect(Collectors.toSet());
        return buildTeam(loadTenantTickets(), breachedTicketIds);
    }

    @Override
    public TicketMySummaryVO mySummary() {
        return buildMySummary(loadTenantTickets(), UserContextHolder.userId());
    }

    private List<TicketEntity> loadTenantTickets() {
        return ticketMapper.selectList(Wrappers.<TicketEntity>lambdaQuery()
                .eq(TicketEntity::getTenantId, currentTenantId())
                );
    }

    private String currentTenantId() {
        Integer tenantId = UserContextHolder.current().getTenantId();
        if (tenantId == null) {
            throw new BusinessException("ticket.tenant.context.missing");
        }
        return String.valueOf(tenantId);
    }

    TicketOverviewVO buildOverview(List<TicketEntity> tickets, List<TicketSlaMonitorVO> slaRows, LocalDate today) {
        Map<String, Long> statusCounts = new LinkedHashMap<>();
        for (TicketStatusEnum status : TicketStatusEnum.values()) {
            statusCounts.put(status.getCode(), 0L);
        }
        Map<Integer, Long> priorityCounts = new LinkedHashMap<>();
        for (int priority = 1; priority <= 4; priority++) {
            priorityCounts.put(priority, 0L);
        }
        Map<Integer, Long> serviceCounts = new HashMap<>();
        for (TicketEntity ticket : tickets) {
            statusCounts.merge(ticket.getStatus(), 1L, Long::sum);
            if (ticket.getPriority() != null) {
                priorityCounts.merge(ticket.getPriority(), 1L, Long::sum);
            }
            if (ticket.getServiceId() != null) {
                serviceCounts.merge(ticket.getServiceId(), 1L, Long::sum);
            }
        }
        Map<LocalDate, long[]> daily = new LinkedHashMap<>();
        for (int offset = DAILY_WINDOW_DAYS - 1; offset >= 0; offset--) {
            daily.put(today.minusDays(offset), new long[2]);
        }
        for (TicketEntity ticket : tickets) {
            if (ticket.getCreatedTime() != null) {
                long[] createdBucket = daily.get(ticket.getCreatedTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
                if (createdBucket != null) {
                    createdBucket[0]++;
                }
            }
            if (ticket.getClosedAt() != null) {
                long[] closedBucket = daily.get(ticket.getClosedAt().toLocalDate());
                if (closedBucket != null) {
                    closedBucket[1]++;
                }
            }
        }
        List<TicketDailyCountVO> recentDaily = new ArrayList<>();
        daily.forEach((date, counts) -> {
            TicketDailyCountVO vo = new TicketDailyCountVO();
            vo.setDate(date.format(DAY_FORMAT));
            vo.setCreated(counts[0]);
            vo.setClosed(counts[1]);
            recentDaily.add(vo);
        });
        TicketOverviewVO vo = new TicketOverviewVO();
        vo.setTotal(tickets.size());
        vo.setStatusCounts(statusCounts);
        vo.setPriorityCounts(priorityCounts);
        vo.setServiceCounts(serviceCounts);
        vo.setSlaWarning(slaRows.stream().filter(v -> SlaStatusEnum.WARNING.getCode().equals(v.getSlaStatus())).count());
        vo.setSlaBreached(slaRows.stream().filter(v -> SlaStatusEnum.BREACHED.getCode().equals(v.getSlaStatus())).count());
        vo.setRecentDaily(recentDaily);
        return vo;
    }

    TicketTeamVO buildTeam(List<TicketEntity> tickets, Set<Integer> breachedTicketIds) {
        Map<Integer, TicketTeamRowVO> groups = new LinkedHashMap<>();
        Map<Integer, TicketTeamRowVO> assignees = new LinkedHashMap<>();
        for (TicketEntity ticket : tickets) {
            boolean active = !TERMINAL_STATUSES.contains(ticket.getStatus());
            boolean breached = breachedTicketIds.contains(ticket.getId());
            if (ticket.getAssigneeGroupId() != null) {
                TicketTeamRowVO row = groups.computeIfAbsent(ticket.getAssigneeGroupId(), id -> {
                    TicketTeamRowVO created = new TicketTeamRowVO();
                    created.setGroupId(id);
                    return created;
                });
                accumulate(row, active, breached);
            }
            if (ticket.getAssigneeId() != null) {
                TicketTeamRowVO row = assignees.computeIfAbsent(ticket.getAssigneeId(), id -> {
                    TicketTeamRowVO created = new TicketTeamRowVO();
                    created.setAssigneeId(id);
                    return created;
                });
                accumulate(row, active, breached);
            }
        }
        TicketTeamVO vo = new TicketTeamVO();
        vo.setByGroup(sorted(groups.values()));
        vo.setByAssignee(sorted(assignees.values()));
        return vo;
    }

    private void accumulate(TicketTeamRowVO row, boolean active, boolean breached) {
        row.setTotal(row.getTotal() + 1);
        if (active) {
            row.setActive(row.getActive() + 1);
        }
        if (breached) {
            row.setBreached(row.getBreached() + 1);
        }
    }

    private List<TicketTeamRowVO> sorted(Collection<TicketTeamRowVO> rows) {
        return rows.stream()
                .sorted(Comparator.comparingLong(TicketTeamRowVO::getActive).reversed()
                        .thenComparing(Comparator.comparingLong(TicketTeamRowVO::getTotal).reversed()))
                .collect(Collectors.toList());
    }

    TicketMySummaryVO buildMySummary(List<TicketEntity> tickets, Integer userId) {
        Map<String, Long> statusCounts = new LinkedHashMap<>();
        for (TicketStatusEnum status : TicketStatusEnum.values()) {
            statusCounts.put(status.getCode(), 0L);
        }
        long total = 0;
        if (userId != null) {
            for (TicketEntity ticket : tickets) {
                if (userId.equals(ticket.getRequesterId())) {
                    statusCounts.merge(ticket.getStatus(), 1L, Long::sum);
                    total++;
                }
            }
        }
        TicketMySummaryVO vo = new TicketMySummaryVO();
        vo.setTotal(total);
        vo.setStatusCounts(statusCounts);
        return vo;
    }
}
