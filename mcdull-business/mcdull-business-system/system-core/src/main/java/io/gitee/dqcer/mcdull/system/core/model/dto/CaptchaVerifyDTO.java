package io.gitee.dqcer.mcdull.system.core.model.dto;

import cloud.tianai.captcha.validator.common.model.dto.ImageCaptchaTrack;
import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 行为验证码校验请求（字段与 tianai web-sdk 提交格式一致）。
 */
@Data
@Schema(name = "行为验证码校验请求")
public class CaptchaVerifyDTO implements DTO {

    @NotBlank(message = "验证码id不能为空")
    @Schema(description = "验证码id")
    private String id;

    @NotNull(message = "验证码轨迹不能为空")
    @Schema(description = "操作轨迹")
    private ImageCaptchaTrack data;
}
