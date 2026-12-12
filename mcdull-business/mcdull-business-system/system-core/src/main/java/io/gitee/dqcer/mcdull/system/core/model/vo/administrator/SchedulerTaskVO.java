package io.gitee.dqcer.mcdull.system.core.model.vo.administrator;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import io.gitee.dqcer.mcdull.framework.json.serialize.DynamicDateFormat;
import io.gitee.dqcer.mcdull.framework.json.serialize.DynamicDateSerialize;
import lombok.Data;

import java.util.Date;

/**
 * 平台端定时任务视图。
 *
 * @author dqcer
 */
@Data
public class SchedulerTaskVO {

    private String taskName;

    private String taskInstance;

    /** PAUSED / RUNNING / FAILED / SUCCESS / PENDING */
    private String status;

    private boolean paused;

    private boolean picked;

    private String pickedBy;

    @JsonSerialize(using = DynamicDateSerialize.class)
    @DynamicDateFormat(enableTimezone = true, showTime = true)
    private Date executionTime;

    @JsonSerialize(using = DynamicDateSerialize.class)
    @DynamicDateFormat(enableTimezone = true, showTime = true)
    private Date lastSuccess;

    @JsonSerialize(using = DynamicDateSerialize.class)
    @DynamicDateFormat(enableTimezone = true, showTime = true)
    private Date lastFailure;

    @JsonSerialize(using = DynamicDateSerialize.class)
    @DynamicDateFormat(enableTimezone = true, showTime = true)
    private Date lastHeartbeat;

    private int consecutiveFailures;
}
