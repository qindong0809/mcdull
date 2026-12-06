package io.gitee.dqcer.mcdull.system.core.model.entity.administrator;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
@TableName("administrator_i18n_language")
public class AdminI18nLanguageEntity extends BaseEntity<Integer> {

    private static final long serialVersionUID = 1L;

    private String languageCode;

    private String languageName;

    private Integer sort;

    private String description;

    private Boolean isDefault;
}
