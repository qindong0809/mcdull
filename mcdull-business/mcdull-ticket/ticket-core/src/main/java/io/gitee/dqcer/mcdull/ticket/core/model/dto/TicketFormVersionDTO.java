package io.gitee.dqcer.mcdull.ticket.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 表单版本保存/发布入参。
 *
 * <p>草稿可反复修改；发布时服务端校验 Schema 合法性并冻结版本，已发布版本不可再改。</p>
 */
@Data
public class TicketFormVersionDTO implements DTO {

    @NotNull(message = "ticket.form.definition.id.required")
    private Integer definitionId;

    /** 仅草稿保存时可指定已有版本 ID；发布时忽略 */
    private Integer versionId;

    @NotBlank(message = "ticket.form.schema.required")
    private String jsonSchema;

    /** true=发布为新版本；false=仅保存草稿 */
    private Boolean publish;
}
