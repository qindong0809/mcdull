package io.gitee.dqcer.mcdull.system.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.dto.PagedDTO;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class DatasourceQueryDTO extends PagedDTO {
    private String datasourceName;
    private Boolean inactive;
}
