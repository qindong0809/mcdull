package io.gitee.dqcer.mcdull.system.core.model.vo.administrator;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

import java.util.Date;

@Data
public class I18nLanguageVO implements VO {

    private Integer id;

    private String languageCode;

    private String languageName;

    private Integer sort;

    private String description;

    private Boolean isDefault;

    private Boolean inactive;

    private Date createdTime;
}
