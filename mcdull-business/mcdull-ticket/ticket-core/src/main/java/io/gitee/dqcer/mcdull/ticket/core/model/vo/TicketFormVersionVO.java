package io.gitee.dqcer.mcdull.ticket.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 表单版本视图（设计器加载 / 历史工单回放）。
 */
@Data
public class TicketFormVersionVO implements VO {

    private Integer id;

    private Integer definitionId;

    private Integer version;

    private String jsonSchema;

    private String status;

    private LocalDateTime createdTime;
}
