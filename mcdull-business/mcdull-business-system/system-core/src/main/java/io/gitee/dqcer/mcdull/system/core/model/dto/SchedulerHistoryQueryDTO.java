package io.gitee.dqcer.mcdull.system.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.dto.PagedDTO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.Instant;

/**
 * 平台端任务执行记录查询条件。
 *
 * @author dqcer
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SchedulerHistoryQueryDTO extends PagedDTO {

    /** 任务名称 */
    private String taskName;

    /** 执行状态：RUNNING / SUCCESS / FAILED / LOST */
    private String status;

    /** 开始时间 */
    private Instant startTime;

    /** 结束时间 */
    private Instant endTime;
}
