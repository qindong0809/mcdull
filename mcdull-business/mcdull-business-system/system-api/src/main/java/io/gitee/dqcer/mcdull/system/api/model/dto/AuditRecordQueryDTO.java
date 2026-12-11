package io.gitee.dqcer.mcdull.system.api.model.dto;

import io.gitee.dqcer.mcdull.framework.base.dto.PagedDTO;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 审计分页查询 DTO（共享给业务模块）。
 *
 * <p>契约层独立 DTO，不复用 system-core 的 BizAuditQueryDTO（后者带 @SchemaEnum 等 core 概念）。</p>
 *
 * @author dqcer
 */
@Setter
@Getter
@ToString
public class AuditRecordQueryDTO extends PagedDTO {

    /** 业务类型码（过滤条件） */
    private String bizTypeCode;

    /** 业务动作：1新增 2修改 3启用 4停用 5删除 */
    private Integer operation;

    /** 业务索引 */
    private String bizIndex;

    /** 操作人登录名 */
    private String operator;
}
