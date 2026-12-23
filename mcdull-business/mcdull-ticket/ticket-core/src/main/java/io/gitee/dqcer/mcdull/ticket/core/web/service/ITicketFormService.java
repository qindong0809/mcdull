package io.gitee.dqcer.mcdull.ticket.core.web.service;

import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketFormDefinitionDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketFormVersionDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketFormDefinitionVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketFormSnapshotVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketFormVersionVO;

import java.util.List;

/**
 * 表单定义、版本与历史回放服务。
 */
public interface ITicketFormService {

    Integer saveDefinition(TicketFormDefinitionDTO dto);

    List<TicketFormDefinitionVO> listDefinitions();

    Integer saveVersion(TicketFormVersionDTO dto);

    List<TicketFormVersionVO> listVersions(Integer definitionId);

    TicketFormVersionVO getVersion(Integer versionId);

    TicketFormSnapshotVO getTicketFormSnapshot(Integer ticketId);
}
