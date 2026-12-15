package io.gitee.dqcer.mcdull.system.api.model.vo;

import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 审计记录 VO（共享给业务模块）。
 *
 * @author dqcer
 */
@Setter
@Getter
public class AuditRecordVO {

    private Integer id;

    /** 应用编码 */
    private String applicationCode;

    /** 审计目录码 */
    private String catalogCode;

    /** 审计目录名称 */
    private String catalogName;

    /** 业务索引 */
    private String bizIndex;

    /** 业务主键 */
    private Integer bizId;

    /** 业务动作码 */
    private Integer operation;

    /** 业务动作名称 */
    private String operationName;

    /** 审计描述 */
    private String comment;

    /** 操作人 ID */
    private Integer operatorId;

    /** 操作人登录名快照 */
    private String operator;

    /** 操作人名称 */
    private String operatorName;

    /** 操作时间 */
    private Date operationTime;

    /** 字段差异 */
    private List<AuditFieldDiffVO> diffList;
}
