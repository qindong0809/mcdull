package io.gitee.dqcer.mcdull.system.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 压缩包条目临时令牌申请参数。
 */
@Data
public class UnzipEntryTokenDTO implements DTO {

    @Schema(description = "压缩包文件key")
    @NotBlank(message = "压缩包文件key 不能为空")
    private String fileKey;

    @Schema(description = "压缩包内路径")
    @NotBlank(message = "压缩包内路径 不能为空")
    private String entryPath;

    @Schema(description = "用途：PREVIEW / DOWNLOAD")
    private String purpose = "PREVIEW";
}
