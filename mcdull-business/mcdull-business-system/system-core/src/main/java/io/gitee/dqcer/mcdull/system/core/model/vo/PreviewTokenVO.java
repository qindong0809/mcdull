package io.gitee.dqcer.mcdull.system.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 预览令牌结果。
 */
@Data
public class PreviewTokenVO implements VO {

    @Schema(description = "预览令牌")
    private String token;

    @Schema(description = "内联预览地址")
    private String inlineUrl;

    @Schema(description = "有效期，单位秒")
    private int expiresIn;

    @Schema(description = "建议查看器")
    private String viewer;

    @Schema(description = "文件大小，单位字节")
    private long size;

    @Schema(description = "内容类型")
    private String contentType;
}
