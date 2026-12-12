package io.gitee.dqcer.mcdull.system.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 预览令牌申请参数。
 */
@Data
public class PreviewTokenCreateDTO implements DTO {

    @Schema(description = "文件key")
    @NotBlank(message = "文件key 不能为空")
    private String fileKey;

    @Schema(description = "用途，默认 INLINE")
    private String purpose = "INLINE";
}
