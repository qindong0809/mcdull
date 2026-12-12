package io.gitee.dqcer.mcdull.system.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * ZIP 预检参数。
 */
@Data
public class UnzipInspectDTO implements DTO {

    @Schema(description = "压缩包文件key")
    @NotBlank(message = "压缩包文件key 不能为空")
    private String fileKey;
}
