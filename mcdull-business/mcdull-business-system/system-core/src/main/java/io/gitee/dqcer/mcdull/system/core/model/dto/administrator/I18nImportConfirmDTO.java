package io.gitee.dqcer.mcdull.system.core.model.dto.administrator;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import lombok.Data;

import java.util.List;

@Data
public class I18nImportConfirmDTO implements DTO {

    private String batchNo;

    private Boolean force;

    private List<I18nImportItemDTO> items;
}
