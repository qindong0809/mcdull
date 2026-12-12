package io.gitee.dqcer.mcdull.system.core.model.vo.administrator;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import io.gitee.dqcer.mcdull.framework.json.serialize.DynamicDateFormat;
import io.gitee.dqcer.mcdull.framework.json.serialize.DynamicDateSerialize;
import lombok.Data;

import java.util.Date;

/**
 * 平台端任务执行记录视图。
 *
 * @author dqcer
 */
@Data
public class SchedulerExecutionVO {

    private Long id;

    private String taskName;

    private String taskInstance;

    @JsonSerialize(using = DynamicDateSerialize.class)
    @DynamicDateFormat(enableTimezone = true, showTime = true)
    private Date scheduledAt;

    @JsonSerialize(using = DynamicDateSerialize.class)
    @DynamicDateFormat(enableTimezone = true, showTime = true)
    private Date startedAt;

    @JsonSerialize(using = DynamicDateSerialize.class)
    @DynamicDateFormat(enableTimezone = true, showTime = true)
    private Date completedAt;

    /** RUNNING / SUCCESS / FAILED / LOST */
    private String status;

    /** 执行耗时（毫秒） */
    private Long durationMs;

    /** 调度延迟（实际开始 - 计划执行，毫秒） */
    private Long delayMs;

    private String executorNode;

    private String failureMessage;

    private Integer attemptNumber;

    private String traceId;

    @JsonSerialize(using = DynamicDateSerialize.class)
    @DynamicDateFormat(enableTimezone = true, showTime = true)
    private Date createdTime;
}
