package io.gitee.dqcer.mcdull.ticket.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

/**
 * 服务目录分类 VO。
 */
@Data
public class ServiceCategoryVO implements VO {

    private Integer id;

    private String categoryCode;

    private String categoryName;

    private Integer parentId;

    private String icon;

    private Integer sort;
}
