package io.gitee.dqcer.mcdull.system.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 压缩包多选临时导出参数。
 */
@Data
public class UnzipExportDTO implements DTO {

    @Schema(description = "压缩包文件key")
    @NotBlank(message = "压缩包文件key 不能为空")
    private String fileKey;

    @Schema(description = "要导出的条目路径")
    @NotEmpty(message = "导出条目不能为空")
    private List<String> entryPaths;
}
