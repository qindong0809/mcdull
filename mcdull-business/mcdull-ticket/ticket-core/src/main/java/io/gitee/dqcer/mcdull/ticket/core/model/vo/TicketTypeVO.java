package io.gitee.dqcer.mcdull.ticket.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

/**
 * 工单类型视图。
 */
@Data
public class TicketTypeVO implements VO {

    private Integer id;

    private String code;

    private String name;

    private Boolean approvalRequired;

    private Integer defaultFormVersionId;

    private Integer defaultGroupId;

    private Integer defaultSlaPolicyId;

    private Integer sort;
}
