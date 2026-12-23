package io.gitee.dqcer.mcdull.ticket.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

/**
 * 历史工单动态表单回放视图（创建时冻结的 Schema + 扩展值）。
 */
@Data
public class TicketFormSnapshotVO implements VO {

    private Integer ticketId;

    private Integer formVersionId;

    private Integer version;

    private String schemaSnapshot;

    private String typedDataJson;
}
