package io.gitee.dqcer.mcdull.system.core.model.dto.administrator;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.validator.constraints.Length;

@Getter
@Setter
@ToString
public class I18nMessageSaveDTO implements DTO {

    private Integer id;

    @Schema(description = "范围: frontend/backend/framework")
    @NotBlank(message = "范围不能为空")
    private String scope;

    @Schema(description = "应用编码")
    @NotBlank(message = "系统不能为空")
    private String applicationCode;

    @Schema(description = "键代码")
    @NotBlank(message = "键代码不能为空")
    @Length(max = 128, message = "键代码不能超过128字符")
    private String keyCode;

    @Schema(description = "消息JSON")
    @NotBlank(message = "消息JSON不能为空")
    private String messageJson;

    @Schema(description = "是否发布")
    private Boolean publish;

    @Schema(description = "是否失活")
    private Boolean inactive;
}
