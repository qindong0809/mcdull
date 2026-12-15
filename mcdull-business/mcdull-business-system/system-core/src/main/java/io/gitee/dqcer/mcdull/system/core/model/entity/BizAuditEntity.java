package io.gitee.dqcer.mcdull.system.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.TimestampEntity;
import io.gitee.dqcer.mcdull.system.core.model.enums.OperationTypeEnum;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * biz audit
 *
 * @author dqcer
 * @since 2022/11/07
 */
@Getter
@Setter
@TableName("sys_biz_audit")
public class BizAuditEntity extends TimestampEntity<Integer> {

    private static final long serialVersionUID = 1L;

    private String traceId;

    private String applicationCode;

    private String catalogCode;

    /**
     * {@link OperationTypeEnum}
     */
    private Integer operation;

    private String bizIndex;

    private Integer bizId;

    private String comment;

    private Integer operatorId;

    private String operator;

    private Date operationTime;

    private String ext;
}
