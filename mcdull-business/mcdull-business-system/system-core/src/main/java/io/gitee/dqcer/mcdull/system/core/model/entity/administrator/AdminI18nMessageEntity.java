package io.gitee.dqcer.mcdull.system.core.model.entity.administrator;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
@TableName("administrator_i18n_message")
public class AdminI18nMessageEntity extends BaseEntity<Integer> {

    private static final long serialVersionUID = 1L;

    private String scope;

    private String applicationCode;

    private String keyCode;

    private String messageJson;

    private Boolean publish;
}
