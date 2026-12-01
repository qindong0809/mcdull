package io.gitee.dqcer.mcdull.system.core.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class TenantUpdateDTO extends TenantAddDTO {
    @NotNull(message = "租户ID不能为空")
    private Integer id;
}
