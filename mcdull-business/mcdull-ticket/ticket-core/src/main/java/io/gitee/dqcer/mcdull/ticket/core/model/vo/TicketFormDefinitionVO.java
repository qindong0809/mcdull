package io.gitee.dqcer.mcdull.ticket.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 表单定义视图。
 */
@Data
public class TicketFormDefinitionVO implements VO {

    private Integer id;

    private String code;

    private String name;

    private Integer currentVersion;

    private LocalDateTime createdTime;
}
