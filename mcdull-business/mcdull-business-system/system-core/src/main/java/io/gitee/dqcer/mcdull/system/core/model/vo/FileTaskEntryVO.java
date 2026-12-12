package io.gitee.dqcer.mcdull.system.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 文件任务条目结果。
 */
@Data
public class FileTaskEntryVO implements VO {

    @Schema(description = "压缩包内路径")
    private String sourcePath;

    @Schema(description = "条目大小")
    private Long entrySize;

    @Schema(description = "状态：1成功 4失败")
    private Integer status;

    @Schema(description = "结果文件key")
    private String targetFileKey;

    @Schema(description = "错误信息")
    private String errorMessage;
}
