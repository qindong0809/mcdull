package io.gitee.dqcer.mcdull.ticket.core.web.service;

import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketActionDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketAssignDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketCreateDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketQueryDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketResolveDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketTransitionVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketVO;

import java.util.List;

/**
 * 工单应用服务：命令编排与查询，业务规则在状态机与实体不变式中表达。
 */
public interface ITicketService {

    Integer create(TicketCreateDTO dto);

    TicketVO getDetail(Integer id);

    PagedVO<TicketVO> getList(TicketQueryDTO dto);

    List<TicketTransitionVO> getTimeline(Integer id);

    void accept(Integer id, TicketActionDTO dto);

    void reject(Integer id, TicketActionDTO dto);

    void withdraw(Integer id, TicketActionDTO dto);

    void assign(Integer id, TicketAssignDTO dto);

    void transfer(Integer id, TicketAssignDTO dto);

    void suspend(Integer id, TicketActionDTO dto);

    void resume(Integer id, TicketActionDTO dto);

    void resolve(Integer id, TicketResolveDTO dto);

    void confirm(Integer id, TicketActionDTO dto);

    void rejectToHandle(Integer id, TicketActionDTO dto);

    void close(Integer id, TicketActionDTO dto);

    void reopen(Integer id, TicketActionDTO dto);
}
