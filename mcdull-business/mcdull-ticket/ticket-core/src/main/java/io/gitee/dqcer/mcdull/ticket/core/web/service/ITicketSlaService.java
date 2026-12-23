package io.gitee.dqcer.mcdull.ticket.core.web.service;

import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketSlaPolicyDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketSlaMonitorVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketSlaPolicyVO;

import java.util.List;

/**
 * SLA 策略与监控服务。
 */
public interface ITicketSlaService {

    Integer savePolicy(TicketSlaPolicyDTO dto);

    List<TicketSlaPolicyVO> listPolicies();

    List<TicketSlaMonitorVO> monitor();
}
