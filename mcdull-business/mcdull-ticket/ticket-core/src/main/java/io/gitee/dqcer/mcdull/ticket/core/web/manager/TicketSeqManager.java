package io.gitee.dqcer.mcdull.ticket.core.web.manager;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.ticket.core.domain.TicketNoGenerator;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketSeqEntity;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketSeqMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * 工单编号发号器。
 *
 * <p>独立事务（REQUIRES_NEW）原子递增 tk_ticket_seq，保证并发/跨节点发号唯一，
 * 且工单主事务回滚不会导致编号回退产生重复。租户 ID 由可信上下文注入。</p>
 */
@Component
public class TicketSeqManager {

    @Resource
    private TicketSeqMapper ticketSeqMapper;

    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public String nextTicketNo(String tenantId) {
        String seqDate = TicketNoGenerator.seqDate(LocalDate.now());
        LambdaQueryWrapper<TicketSeqEntity> query = Wrappers.<TicketSeqEntity>lambdaQuery()
                .eq(TicketSeqEntity::getTenantId, tenantId)
                .eq(TicketSeqEntity::getSeqDate, seqDate);
        TicketSeqEntity seq = ticketSeqMapper.selectOne(query);
        long value;
        if (seq == null) {
            seq = new TicketSeqEntity();
            seq.setTenantId(tenantId);
            seq.setSeqDate(seqDate);
            seq.setCurrentValue(1L);
            if (ticketSeqMapper.insert(seq) <= 0) {
                throw new BusinessException("ticket.no.generate.failed");
            }
            value = 1L;
        } else {
            value = seq.getCurrentValue() + 1;
            TicketSeqEntity update = new TicketSeqEntity();
            update.setId(seq.getId());
            update.setCurrentValue(value);
            if (ticketSeqMapper.updateById(update) <= 0) {
                throw new BusinessException("ticket.no.generate.failed");
            }
        }
        return TicketNoGenerator.generate(LocalDate.now(), value);
    }
}
