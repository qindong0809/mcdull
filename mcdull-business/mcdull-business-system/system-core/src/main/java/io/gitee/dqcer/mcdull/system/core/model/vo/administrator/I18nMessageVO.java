package io.gitee.dqcer.mcdull.system.core.model.vo.administrator;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

import java.util.Date;

@Data
public class I18nMessageVO implements VO {

    private Integer id;

    private String scope;

    private String applicationCode;

    private String keyCode;

    private String messageJson;

    private Boolean publish;

    private Boolean inactive;

    private Date updatedTime;
}
