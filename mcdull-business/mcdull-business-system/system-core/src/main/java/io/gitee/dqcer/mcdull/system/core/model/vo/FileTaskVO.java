package io.gitee.dqcer.mcdull.system.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 文件任务状态与结果。
 */
@Data
public class FileTaskVO implements VO {

    @Schema(description = "任务ID")
    private Integer id;

    @Schema(description = "任务号")
    private String taskNo;

    @Schema(description = "任务类型：1解压")
    private Integer taskType;

    @Schema(description = "源文件key")
    private String sourceFileKey;

    @Schema(description = "源文件名")
    private String sourceFileName;

    @Schema(description = "状态：0排队 1运行 2成功 3部分成功 4失败 5取消")
    private Integer status;

    @Schema(description = "阶段")
    private String stage;

    @Schema(description = "进度百分比")
    private Integer progress;

    @Schema(description = "总条目数")
    private Integer totalEntries;

    @Schema(description = "已处理条目数")
    private Integer processedEntries;

    @Schema(description = "成功条目数")
    private Integer successEntries;

    @Schema(description = "失败条目数")
    private Integer failedEntries;

    @Schema(description = "错误信息")
    private String errorMessage;

    @Schema(description = "结果文件列表")
    private List<FileVO> resultFiles;

    @Schema(description = "开始时间")
    private Date startedTime;

    @Schema(description = "完成时间")
    private Date finishedTime;
}
