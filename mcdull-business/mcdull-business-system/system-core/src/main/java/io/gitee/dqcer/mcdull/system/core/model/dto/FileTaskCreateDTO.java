package io.gitee.dqcer.mcdull.system.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * 文件任务创建参数。
 */
@Data
public class FileTaskCreateDTO implements DTO {

    @Schema(description = "幂等请求号")
    @NotBlank(message = "幂等请求号 不能为空")
    private String requestId;

    @Schema(description = "源文件key")
    @NotBlank(message = "源文件key 不能为空")
    private String sourceFileKey;

    @Schema(description = "任务类型：1解压")
    private Integer taskType;

    @Schema(description = "解压条目路径，为空表示全部")
    private List<String> entryPaths;

    @Schema(description = "目标文件夹类型")
    private Integer targetFolderType;

    @Schema(description = "同名文件是否覆盖")
    private Boolean overwrite = false;

    @Schema(description = "是否扁平化目录")
    private Boolean flatten = false;
}
