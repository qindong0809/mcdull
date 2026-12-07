package io.gitee.dqcer.mcdull.workflow.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

/**
 * 幂等与去重守卫记录。
 * <p>
 * 作为 Instance 聚合的内部实体，与业务写在同一个事务中落库。
 *
 * @author dqcer
 */
@Data
@TableName("workflow_idempotency")
public class WorkflowIdempotencyEntity {

    @TableId
    private Long id;

    private String tenantId;

    private String bizType;

    private String bizKey;

    private String requestHash;

    private String status;

    private String responseJson;

    private Date expireAt;

    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;
}
