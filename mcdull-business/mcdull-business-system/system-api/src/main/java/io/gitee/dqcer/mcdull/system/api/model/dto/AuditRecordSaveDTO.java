package io.gitee.dqcer.mcdull.system.api.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 审计上报 DTO（共享给业务模块）。
 *
 * <p>只传转换后的结果：comment 由业务侧 AuditUtil 生成，system 不做描述、不认识业务注解。</p>
 *
 * @author dqcer
 */
@Setter
@Getter
@ToString
public class AuditRecordSaveDTO {

    /** 应用编码（如 workflow / blaze） */
    @Size(max = 64, message = "应用编码最多64字符")
    private String applicationCode;

    /** 审计目录码（如 system:user:write） */
    @NotBlank(message = "审计目录码不能为空")
    @Size(max = 64, message = "审计目录码最多64字符")
    private String catalogCode;

    /** 业务动作码：1新增 2修改 3启用 4停用 5删除 */
    @NotNull(message = "业务动作不能为空")
    private Integer operation;

    /** 业务索引（如菜单名、流程定义 key） */
    @Size(max = 128, message = "业务索引最多128字符")
    private String bizIndex;

    /** 业务主键 */
    private Integer bizId;

    /** 审计描述（业务侧转换后的字符串） */
    @Size(max = 4000, message = "审计描述最多4000字符")
    private String comment;

    /** 操作人 ID */
    @NotNull(message = "操作人ID不能为空")
    private Integer operatorId;

    /** 操作人登录名快照 */
    @NotBlank(message = "操作人不能为空")
    @Size(max = 64, message = "操作人最多64字符")
    private String operator;

    /** 操作时间 */
    @NotNull(message = "操作时间不能为空")
    private Date operationTime;

    /** 扩展字段（JSON 字符串） */
    @Size(max = 4000, message = "扩展字段最多4000字符")
    private String ext;
}
