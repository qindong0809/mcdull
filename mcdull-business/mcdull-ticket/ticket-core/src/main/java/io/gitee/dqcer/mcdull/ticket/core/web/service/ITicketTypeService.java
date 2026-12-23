package io.gitee.dqcer.mcdull.ticket.core.web.service;

import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketTypeDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketTypeVO;

import java.util.List;

/**
 * 工单类型配置服务。
 */
public interface ITicketTypeService {

    Integer save(TicketTypeDTO dto);

    List<TicketTypeVO> list();
}
