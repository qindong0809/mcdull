package io.gitee.dqcer.mcdull.assistant.api.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 工单处理建议入参（上下文映射 DTO）。
 *
 * <p>只传工单侧组装并脱敏后的只读上下文，不传数据库连接、不传内部备注；
 * AI 不拥有工单聚合根，也不得据此执行任何写操作。</p>
 */
@Data
public class TicketAdviceQueryDTO implements DTO {

    @NotBlank(message = "assistant.tenant.required")
    private String tenantId;

    private Integer ticketId;

    @NotBlank(message = "assistant.title.required")
    private String title;

    private String description;

    private String status;

    private Integer priority;

    private String serviceName;
}
