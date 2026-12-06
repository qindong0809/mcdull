package io.gitee.dqcer.mcdull.system.core.model.dto.administrator;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import lombok.Data;

@Data
public class I18nImportItemDTO implements DTO {

    private String scope;

    private String applicationCode;

    private String keyCode;

    private String messageJson;

    private Boolean publish;

    private Boolean inactive;

    private String action;

    private String oldMessageJson;

    private String message;
}
