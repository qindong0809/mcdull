package io.gitee.dqcer.mcdull.system.core.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 行为验证码 VO：字段与 tianai 前端 SDK 约定保持一致。
 */
@Data
public class CaptchaVO {

    @Schema(description = "验证码类型，如 SLIDER")
    private String type;

    @Schema(description = "验证码唯一标识")
    private String id;

    @Schema(description = "背景图（base64）")
    private String backgroundImage;

    @Schema(description = "滑块模板图（base64）")
    private String templateImage;

    @Schema(description = "背景图宽度")
    private Integer backgroundImageWidth;

    @Schema(description = "背景图高度")
    private Integer backgroundImageHeight;

    @Schema(description = "模板图宽度")
    private Integer templateImageWidth;

    @Schema(description = "模板图高度")
    private Integer templateImageHeight;

    @Schema(description = "校验附加数据")
    private Object data;

    @Schema(description = "过期时间（秒）")
    private Integer expireSeconds;
}
