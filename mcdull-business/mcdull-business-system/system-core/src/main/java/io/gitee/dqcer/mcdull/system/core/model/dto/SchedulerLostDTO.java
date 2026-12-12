package io.gitee.dqcer.mcdull.system.core.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 清理超时卡死记录的参数。
 *
 * @author dqcer
 */
@Data
public class SchedulerLostDTO {

    /** 判定超时阈值（毫秒），应大于任务最长执行时间 */
    @NotNull(message = "超时阈值不能为空")
    @Min(value = 1000, message = "超时阈值不能小于 1000 毫秒")
    private Long timeoutMs = 60000L;
}
