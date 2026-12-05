package io.gitee.dqcer.mcdull.system.core.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 个人设置 返回客户端参数
 *
 * @author dqcer
 * @since 2026/12/04
 */
@Getter
@Setter
@ToString
public class UserConfigVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "语言：zh_CN / en_US")
    private String language;

    @Schema(description = "时区标识符，例如 Asia/Shanghai")
    private String timezone;

    @Schema(description = "日期显示格式")
    private String dateFormat;

    @Schema(description = "是否在时间后追加时区标识")
    private Boolean appendTimezoneStyle;
}
