package io.gitee.dqcer.mcdull.system.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 压缩包临时访问令牌结果。
 */
@Data
public class ArchiveTokenVO implements VO {

    @Schema(description = "临时令牌")
    private String token;

    @Schema(description = "临时访问地址")
    private String url;

    @Schema(description = "有效期，单位秒")
    private int expiresIn;

    @Schema(description = "建议查看器")
    private String viewer;

    @Schema(description = "文件名")
    private String fileName;
}
