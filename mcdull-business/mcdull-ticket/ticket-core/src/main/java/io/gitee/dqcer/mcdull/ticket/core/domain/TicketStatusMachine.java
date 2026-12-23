package io.gitee.dqcer.mcdull.ticket.core.domain;

import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.ticket.api.enums.TicketStatusEnum;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * 工单状态机（Ticket V2.2 第 5.5/5.6 节）。
 *
 * <p>业务不变式显式表达在领域对象中：状态由 Ticket 自身管理，前端不得直接修改，
 * 所有变更必须经业务命令；非法流转一律拒绝，不依赖数据库约束或调用方记得校验。</p>
 */
public final class TicketStatusMachine {

    private static final Map<TicketStatusEnum, Set<TicketStatusEnum>> ALLOWED = new EnumMap<>(TicketStatusEnum.class);

    static {
        ALLOWED.put(TicketStatusEnum.PENDING_APPROVAL, EnumSet.of(
                TicketStatusEnum.PENDING_ACCEPTANCE, TicketStatusEnum.REJECTED, TicketStatusEnum.WITHDRAWN));
        ALLOWED.put(TicketStatusEnum.PENDING_ACCEPTANCE, EnumSet.of(
                TicketStatusEnum.PENDING_ASSIGNMENT, TicketStatusEnum.REJECTED, TicketStatusEnum.WITHDRAWN));
        ALLOWED.put(TicketStatusEnum.PENDING_ASSIGNMENT, EnumSet.of(TicketStatusEnum.IN_PROGRESS));
        ALLOWED.put(TicketStatusEnum.IN_PROGRESS, EnumSet.of(
                TicketStatusEnum.IN_PROGRESS, TicketStatusEnum.SUSPENDED, TicketStatusEnum.PENDING_CONFIRMATION));
        ALLOWED.put(TicketStatusEnum.SUSPENDED, EnumSet.of(TicketStatusEnum.IN_PROGRESS));
        ALLOWED.put(TicketStatusEnum.PENDING_CONFIRMATION, EnumSet.of(
                TicketStatusEnum.CLOSED, TicketStatusEnum.IN_PROGRESS));
        ALLOWED.put(TicketStatusEnum.CLOSED, EnumSet.of(TicketStatusEnum.IN_PROGRESS));
        ALLOWED.put(TicketStatusEnum.REJECTED, EnumSet.noneOf(TicketStatusEnum.class));
        ALLOWED.put(TicketStatusEnum.WITHDRAWN, EnumSet.noneOf(TicketStatusEnum.class));
    }

    private TicketStatusMachine() {
    }

    /**
     * 校验状态流转是否合法，非法流转抛出业务异常。
     */
    public static void assertTransition(TicketStatusEnum from, TicketStatusEnum to) {
        if (from == null || to == null || !allows(from, to)) {
            throw new BusinessException("ticket.status.transition.invalid");
        }
    }

    public static boolean allows(TicketStatusEnum from, TicketStatusEnum to) {
        Set<TicketStatusEnum> targets = ALLOWED.get(from);
        return targets != null && targets.contains(to);
    }

    /**
     * 提交申请后的初始状态：需要审批进入待审批，否则进入待受理。
     */
    public static TicketStatusEnum initialStatus(boolean approvalRequired) {
        return approvalRequired ? TicketStatusEnum.PENDING_APPROVAL : TicketStatusEnum.PENDING_ACCEPTANCE;
    }
}
