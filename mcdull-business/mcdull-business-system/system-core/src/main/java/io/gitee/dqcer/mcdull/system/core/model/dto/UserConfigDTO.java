package io.gitee.dqcer.mcdull.system.core.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 个人设置 接收客户端参数
 *
 * @author dqcer
 * @since 2026/12/04
 */
@Getter
@Setter
@ToString
public class UserConfigDTO {

    private static final long serialVersionUID = 1L;

    @Schema(description = "语言：zh_CN / en_US")
    @NotBlank(message = "语言不能为空")
    @Pattern(regexp = "zh_CN|en_US", message = "语言不合法")
    private String language;

    @Schema(description = "时区标识符，例如 Asia/Shanghai")
    @NotBlank(message = "时区不能为空")
    private String timezone;

    @Schema(description = "日期显示格式")
    @NotBlank(message = "日期格式不能为空")
    @Pattern(regexp = "yyyy-MM-dd|yyyy-MM-dd HH:mm:ss|yyyy/MM/dd HH:mm:ss|dd/MM/yyyy HH:mm:ss|MM/dd/yyyy HH:mm:ss", message = "日期格式不合法")
    private String dateFormat;

    @Schema(description = "是否在时间后追加时区标识")
    @NotNull(message = "时区后缀标识不能为空")
    private Boolean appendTimezoneStyle;
}
