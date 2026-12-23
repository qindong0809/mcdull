package io.gitee.dqcer.mcdull.ticket.core.web.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.gitee.dqcer.mcdull.assistant.api.model.dto.TicketAdviceQueryDTO;
import io.gitee.dqcer.mcdull.assistant.api.model.vo.AssistantAdviceVO;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.ServiceCatalogEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketEntity;
import io.gitee.dqcer.mcdull.ticket.core.web.feign.TicketIntegrationAdapter;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.ServiceCatalogMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.service.ITicketAssistantService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 工单侧 AI 建议编排（上下文映射）。
 *
 * <p>工单仍是数据与规则权威：只向 assistant 传递脱敏的只读上下文（不含内部备注/附件），
 * 不写库、不触发状态流转；AI 不可用时返回 null，由前端提示人工处理。</p>
 */
@Service
public class TicketAssistantServiceImpl implements ITicketAssistantService {

    @Resource
    private TicketMapper ticketMapper;

    @Resource
    private ServiceCatalogMapper serviceCatalogMapper;

    @Resource
    private TicketIntegrationAdapter integrationAdapter;

    @Override
    public AssistantAdviceVO suggest(Integer ticketId) {
        String tenantId = currentTenantId();
        TicketEntity ticket = ticketMapper.selectOne(Wrappers.<TicketEntity>lambdaQuery()
                .eq(TicketEntity::getId, ticketId)
                .eq(TicketEntity::getTenantId, tenantId)
                );
        if (ticket == null) {
            throw new BusinessException("ticket.not.found");
        }
        TicketAdviceQueryDTO dto = new TicketAdviceQueryDTO();
        dto.setTenantId(tenantId);
        dto.setTicketId(ticket.getId());
        dto.setTitle(ticket.getTitle());
        dto.setDescription(ticket.getDescription());
        dto.setStatus(ticket.getStatus());
        dto.setPriority(ticket.getPriority());
        if (ticket.getServiceId() != null) {
            ServiceCatalogEntity service = serviceCatalogMapper.selectOne(Wrappers.<ServiceCatalogEntity>lambdaQuery()
                    .eq(ServiceCatalogEntity::getId, ticket.getServiceId())
                    .eq(ServiceCatalogEntity::getTenantId, tenantId)
                    );
            if (service != null) {
                dto.setServiceName(service.getServiceName());
            }
        }
        return integrationAdapter.suggest(dto);
    }

    private String currentTenantId() {
        Integer tenantId = UserContextHolder.current().getTenantId();
        if (tenantId == null) {
            throw new BusinessException("ticket.tenant.context.missing");
        }
        return String.valueOf(tenantId);
    }
}
