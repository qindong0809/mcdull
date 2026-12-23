package io.gitee.dqcer.mcdull.ticket.core.domain;

import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.ticket.api.enums.TicketStatusEnum;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 工单状态机与编号生成的业务不变式测试。
 */
class TicketStatusMachineTest {

    @Test
    void initialStatusDependsOnApproval() {
        assertEquals(TicketStatusEnum.PENDING_APPROVAL, TicketStatusMachine.initialStatus(true));
        assertEquals(TicketStatusEnum.PENDING_ACCEPTANCE, TicketStatusMachine.initialStatus(false));
    }

    @Test
    void fullLifeCycleIsAllowed() {
        assertTrue(TicketStatusMachine.allows(TicketStatusEnum.PENDING_ACCEPTANCE, TicketStatusEnum.PENDING_ASSIGNMENT));
        assertTrue(TicketStatusMachine.allows(TicketStatusEnum.PENDING_ASSIGNMENT, TicketStatusEnum.IN_PROGRESS));
        assertTrue(TicketStatusMachine.allows(TicketStatusEnum.IN_PROGRESS, TicketStatusEnum.SUSPENDED));
        assertTrue(TicketStatusMachine.allows(TicketStatusEnum.SUSPENDED, TicketStatusEnum.IN_PROGRESS));
        assertTrue(TicketStatusMachine.allows(TicketStatusEnum.IN_PROGRESS, TicketStatusEnum.PENDING_CONFIRMATION));
        assertTrue(TicketStatusMachine.allows(TicketStatusEnum.PENDING_CONFIRMATION, TicketStatusEnum.CLOSED));
        assertTrue(TicketStatusMachine.allows(TicketStatusEnum.CLOSED, TicketStatusEnum.IN_PROGRESS));
    }

    @Test
    void invalidTransitionIsRejected() {
        assertFalse(TicketStatusMachine.allows(TicketStatusEnum.PENDING_ACCEPTANCE, TicketStatusEnum.CLOSED));
        assertFalse(TicketStatusMachine.allows(TicketStatusEnum.WITHDRAWN, TicketStatusEnum.IN_PROGRESS));
        assertFalse(TicketStatusMachine.allows(TicketStatusEnum.REJECTED, TicketStatusEnum.PENDING_ACCEPTANCE));
        assertThrows(BusinessException.class,
                () -> TicketStatusMachine.assertTransition(TicketStatusEnum.PENDING_ACCEPTANCE, TicketStatusEnum.CLOSED));
    }

    @Test
    void withdrawOnlyFromPendingApprovalOrAcceptance() {
        assertTrue(TicketStatusMachine.allows(TicketStatusEnum.PENDING_APPROVAL, TicketStatusEnum.WITHDRAWN));
        assertTrue(TicketStatusMachine.allows(TicketStatusEnum.PENDING_ACCEPTANCE, TicketStatusEnum.WITHDRAWN));
        assertFalse(TicketStatusMachine.allows(TicketStatusEnum.IN_PROGRESS, TicketStatusEnum.WITHDRAWN));
    }

    @Test
    void ticketNoFormatMatchesV22() {
        String no = TicketNoGenerator.generate(LocalDate.of(2026, 12, 23), 42L);
        assertEquals("TK-20261223-00000042", no);
    }
}
