package io.gitee.dqcer.mcdull.system.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 文件预览能力清单，前端据此决定使用哪个查看器。
 */
@Data
public class PreviewCapabilityVO implements VO {

    @Schema(description = "预览功能是否启用")
    private boolean enabled;

    @Schema(description = "各文件类型能力，key 为小写扩展名")
    private Map<String, FileCapability> types = new LinkedHashMap<>();

    @Schema(description = "压缩包解压能力是否启用")
    private boolean unzipEnabled;

    @Schema(description = "服务端转换能力是否启用")
    private boolean convertEnabled;

    @Data
    public static class FileCapability {
        @Schema(description = "查看器标识")
        private String viewer;

        @Schema(description = "是否支持内联流式预览")
        private boolean inline;

        @Schema(description = "是否支持 Range 请求")
        private boolean range;

        @Schema(description = "是否支持服务端结构化解析")
        private boolean serverParse;

        @Schema(description = "服务端转换器")
        private String converter;

        @Schema(description = "最大内联预览大小，单位 MB")
        private long maxSizeMb;

        @Schema(description = "是否可用")
        private boolean enabled = true;
    }
}
