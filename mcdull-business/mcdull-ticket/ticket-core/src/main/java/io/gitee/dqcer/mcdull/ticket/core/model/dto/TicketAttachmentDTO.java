package io.gitee.dqcer.mcdull.ticket.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 附件关联入参（文件已由前端经 system 文件服务上传，此处仅保存关联）。
 */
@Data
public class TicketAttachmentDTO implements DTO {

    @NotNull(message = "ticket.id.required")
    private Integer ticketId;

    @NotBlank(message = "ticket.attachment.fileId.required")
    private String fileId;

    private String purpose;

    /** PUBLIC / INTERNAL */
    private String visibility;
}
