package io.gitee.dqcer.mcdull.system.core.model.dto.administrator;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RoleSaveDTO implements DTO {

    @NotBlank
    private String name;

    @NotBlank
    private String code;

    private String description;

    private Integer sort;
}
