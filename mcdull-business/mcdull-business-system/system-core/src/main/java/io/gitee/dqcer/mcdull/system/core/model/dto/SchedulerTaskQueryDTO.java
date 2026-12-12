package io.gitee.dqcer.mcdull.system.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.dto.PagedDTO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 平台端定时任务列表查询条件。
 *
 * @author dqcer
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SchedulerTaskQueryDTO extends PagedDTO {

    /** 任务名称关键字 */
    private String searchWord;

    /** 状态：PAUSED / RUNNING / FAILED / SUCCESS / PENDING */
    private String status;
}
