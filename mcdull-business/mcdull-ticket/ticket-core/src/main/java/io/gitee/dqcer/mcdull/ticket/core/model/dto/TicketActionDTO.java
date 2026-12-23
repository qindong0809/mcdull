package io.gitee.dqcer.mcdull.ticket.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import lombok.Data;

/**
 * 工单状态命令通用入参（受理/拒绝/撤回/挂起/恢复/重开/关闭）。
 */
@Data
public class TicketActionDTO implements DTO {

    /** 原因说明，部分命令必填，由领域规则校验 */
    private String reason;

    /** 乐观锁版本号 */
    private Integer version;
}
