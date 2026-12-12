package io.gitee.dqcer.mcdull.system.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文件任务条目明细，支持单条重试与审计。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_file_task_entry")
public class FileTaskEntryEntity extends BaseEntity<Integer> {

    private Integer taskId;
    private String sourcePath;
    private Long entrySize;
    private Integer status;
    private String targetFileKey;
    private String errorMessage;
}
