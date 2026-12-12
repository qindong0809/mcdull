package io.gitee.dqcer.mcdull.system.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 文件任务主表：解压、转换等异步任务统一记录。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_file_task")
public class FileTaskEntity extends BaseEntity<Integer> {

    private String taskNo;
    private Integer taskType;
    private String sourceFileKey;
    private String sourceFileName;
    private Long sourceSize;
    private Integer operatorId;
    private Integer tenantId;
    private Integer status;
    private String stage;
    private Integer progress;
    private Integer totalEntries;
    private Integer processedEntries;
    private Integer successEntries;
    private Integer failedEntries;
    private String optionsJson;
    private String resultJson;
    private String errorCode;
    private String errorMessage;
    private String requestId;
    private Date startedTime;
    private Date finishedTime;
    private Date expireTime;
}
