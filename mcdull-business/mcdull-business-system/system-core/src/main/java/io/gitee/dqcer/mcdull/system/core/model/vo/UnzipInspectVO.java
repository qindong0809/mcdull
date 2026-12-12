package io.gitee.dqcer.mcdull.system.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * ZIP 预检结果：虚拟目录树与风险提示。
 */
@Data
public class UnzipInspectVO implements VO {

    @Schema(description = "压缩包文件key")
    private String fileKey;

    @Schema(description = "是否可解压")
    private boolean valid = true;

    @Schema(description = "总体提示")
    private String message;

    @Schema(description = "条目总数")
    private int totalEntries;

    @Schema(description = "解压后总大小")
    private long totalSize;

    @Schema(description = "返回给前端的条目（最多展示 500 项）")
    private List<Entry> entries = new ArrayList<>();

    @Data
    public static class Entry {
        private String path;
        private String name;
        private boolean directory;
        private long size;
        private boolean risk;
        private String reason;
    }
}
