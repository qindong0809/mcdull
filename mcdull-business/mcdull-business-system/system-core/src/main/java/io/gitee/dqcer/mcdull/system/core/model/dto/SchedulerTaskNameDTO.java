package io.gitee.dqcer.mcdull.system.core.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 按任务名称执行操作的参数。
 *
 * @author dqcer
 */
@Data
public class SchedulerTaskNameDTO {

    @NotBlank(message = "任务名称不能为空")
    private String taskName;
}
