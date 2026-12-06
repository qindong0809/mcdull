package io.gitee.dqcer.mcdull.system.core.model.dto.administrator;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.validator.constraints.Length;

@Getter
@Setter
@ToString
public class I18nLanguageSaveDTO implements DTO {

    private Integer id;

    @Schema(description = "语言代码")
    @NotBlank(message = "语言代码不能为空")
    @Length(max = 30, message = "语言代码不能超过30字符")
    private String languageCode;

    @Schema(description = "显示名称")
    @NotBlank(message = "显示名称不能为空")
    @Length(max = 30, message = "显示名称不能超过30字符")
    private String languageName;

    @NotNull(message = "排序不能为空")
    private Integer sort;

    @Length(max = 200, message = "描述不能超过200字符")
    private String description;

    private Boolean isDefault;

    private Boolean inactive;
}
