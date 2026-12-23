package io.gitee.dqcer.mcdull.ticket.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

import java.util.List;

/**
 * 团队运营读模型（按处理组与处理人两个维度聚合）。
 */
@Data
public class TicketTeamVO implements VO {

    private List<TicketTeamRowVO> byGroup;

    private List<TicketTeamRowVO> byAssignee;
}
