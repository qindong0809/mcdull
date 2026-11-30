package io.gitee.dqcer.mcdull.system.facade.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import lombok.Data;

import jakarta.validation.constraints.NotNull;

/**
 * 单据序列号 生成表单（共享给业务模块）
 */
@Data
public class SerialNumberGenerateDTO implements DTO {

    @NotNull(message = "单号id不能为空")
    private Integer serialNumberId;

    @NotNull(message = "生成的数量")
    private Integer count;

}
