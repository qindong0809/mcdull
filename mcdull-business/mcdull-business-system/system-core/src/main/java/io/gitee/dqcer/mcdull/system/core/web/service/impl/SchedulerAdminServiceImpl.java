package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.framework.scheduler.operation.SchedulerAdminPort;
import io.gitee.dqcer.mcdull.framework.scheduler.operation.SchedulerStatus;
import io.gitee.dqcer.mcdull.framework.scheduler.operation.TaskExecutionRecord;
import io.gitee.dqcer.mcdull.framework.scheduler.operation.TaskExecutionVO;
import io.gitee.dqcer.mcdull.framework.scheduler.operation.TaskQueryService;
import io.gitee.dqcer.mcdull.system.core.config.log.OperationLogAsyncEvent;
import io.gitee.dqcer.mcdull.system.core.model.dto.SchedulerHistoryQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.SchedulerTaskQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.OperateLogEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.SchedulerExecutionVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.SchedulerTaskVO;
import io.gitee.dqcer.mcdull.system.core.web.service.ISchedulerAdminService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

/**
 * 平台端定时任务管理实现。
 * <p>查询与管控能力全部通过调度契约模块暴露的接口获得，不接触 db-scheduler 原生类型。
 *
 * @author dqcer
 */
@Slf4j
@Service
public class SchedulerAdminServiceImpl implements ISchedulerAdminService {

    private static final String AUDIT_MODULE = "定时任务管理";

    @Resource
    private TaskQueryService taskQueryService;

    @Resource
    private SchedulerAdminPort schedulerAdminPort;

    @Resource
    private OperationLogAsyncEvent operationLogAsyncEvent;

    @Override
    public PagedVO<SchedulerTaskVO> queryTasks(SchedulerTaskQueryDTO dto) {
        List<TaskExecutionVO> tasks = taskQueryService.listTasks();
        List<SchedulerTaskVO> all = new ArrayList<>();
        for (TaskExecutionVO task : tasks) {
            String status = SchedulerStatus.statusOf(task);
            if (StringUtils.hasText(dto.getSearchWord())
                    && !task.getTaskName().toLowerCase().contains(dto.getSearchWord().toLowerCase())) {
                continue;
            }
            if (StringUtils.hasText(dto.getStatus()) && !dto.getStatus().equals(status)) {
                continue;
            }
            all.add(toTaskVO(task, status));
        }
        all.sort(Comparator.comparing(SchedulerTaskVO::getExecutionTime,
                Comparator.nullsLast(Comparator.naturalOrder())));

        int total = all.size();
        int offset = Math.max(0, (dto.getPageNum() - 1) * dto.getPageSize());
        int end = Math.min(total, offset + dto.getPageSize());
        List<SchedulerTaskVO> list = offset >= end ? new ArrayList<>() : new ArrayList<>(all.subList(offset, end));
        return new PagedVO<>(list, total, dto.getPageSize(), dto.getPageNum());
    }

    @Override
    public PagedVO<SchedulerExecutionVO> queryHistory(SchedulerHistoryQueryDTO dto) {
        int pageNum = dto.getPageNum();
        int pageSize = dto.getPageSize();
        int offset = (pageNum - 1) * pageSize;
        String normalizedStatus = StringUtils.hasText(dto.getStatus()) ? dto.getStatus() : null;
        String normalizedTaskName = StringUtils.hasText(dto.getTaskName()) ? dto.getTaskName() : null;

        int total = taskQueryService.countExecutions(normalizedTaskName, normalizedStatus,
                dto.getStartTime(), dto.getEndTime());
        List<TaskExecutionRecord> records = taskQueryService.executions(normalizedTaskName, normalizedStatus,
                dto.getStartTime(), dto.getEndTime(), offset, pageSize);
        List<SchedulerExecutionVO> list = new ArrayList<>();
        for (TaskExecutionRecord record : records) {
            list.add(toExecutionVO(record));
        }
        return new PagedVO<>(list, total, pageSize, pageNum);
    }

    @Override
    public void trigger(String taskName) {
        schedulerAdminPort.trigger(taskName);
        audit("立即触发", taskName, true);
    }

    @Override
    public void pause(String taskName) {
        schedulerAdminPort.pause(taskName);
        audit("暂停", taskName, true);
    }

    @Override
    public void resume(String taskName) {
        schedulerAdminPort.resume(taskName);
        audit("恢复", taskName, true);
    }

    @Override
    public int purgeHistory() {
        int count = schedulerAdminPort.purgeExpiredHistory();
        audit("清理过期执行记录", "共 " + count + " 条", true);
        return count;
    }

    @Override
    public int cleanLost(long timeoutMs) {
        int count = schedulerAdminPort.markLost(timeoutMs);
        audit("清理卡死记录", "超时 " + timeoutMs + "ms，共 " + count + " 条", true);
        return count;
    }

    private SchedulerTaskVO toTaskVO(TaskExecutionVO task, String status) {
        SchedulerTaskVO vo = new SchedulerTaskVO();
        vo.setTaskName(task.getTaskName());
        vo.setTaskInstance(task.getTaskInstance());
        vo.setStatus(status);
        vo.setPaused(SchedulerStatus.PAUSED.equals(status));
        vo.setPicked(task.isPicked());
        vo.setPickedBy(task.getPickedBy());
        vo.setExecutionTime(toDate(task.getExecutionTime()));
        vo.setLastSuccess(toDate(task.getLastSuccess()));
        vo.setLastFailure(toDate(task.getLastFailure()));
        vo.setLastHeartbeat(toDate(task.getLastHeartbeat()));
        vo.setConsecutiveFailures(task.getConsecutiveFailures());
        return vo;
    }

    private SchedulerExecutionVO toExecutionVO(TaskExecutionRecord record) {
        SchedulerExecutionVO vo = new SchedulerExecutionVO();
        vo.setId(record.getId());
        vo.setTaskName(record.getTaskName());
        vo.setTaskInstance(record.getTaskInstance());
        vo.setScheduledAt(toDate(record.getScheduledAt()));
        vo.setStartedAt(toDate(record.getStartedAt()));
        vo.setCompletedAt(toDate(record.getCompletedAt()));
        vo.setStatus(record.getStatus());
        vo.setDurationMs(duration(record.getStartedAt(), record.getCompletedAt()));
        vo.setDelayMs(duration(record.getScheduledAt(), record.getStartedAt()));
        vo.setExecutorNode(record.getExecutorNode());
        vo.setFailureMessage(record.getFailureMessage());
        vo.setAttemptNumber(record.getAttemptNumber());
        vo.setTraceId(record.getTraceId());
        vo.setCreatedTime(toDate(record.getCreatedTime()));
        return vo;
    }

    private Date toDate(Instant instant) {
        return instant == null ? null : Date.from(instant);
    }

    private Long duration(Instant from, Instant to) {
        if (from == null || to == null) {
            return null;
        }
        return Duration.between(from, to).toMillis();
    }

    private void audit(String action, String target, boolean success) {
        try {
            OperateLogEntity entity = new OperateLogEntity();
            entity.setModule(AUDIT_MODULE);
            entity.setContent(action + "：" + target);
            entity.setUrl("/platform/scheduler");
            entity.setMethod("POST");
            entity.setSuccessFlag(success);
            operationLogAsyncEvent.asyncEvent(entity);
        } catch (Exception e) {
            log.warn("[scheduler-admin] 记录操作日志失败: {}", e.getMessage());
        }
    }
}
