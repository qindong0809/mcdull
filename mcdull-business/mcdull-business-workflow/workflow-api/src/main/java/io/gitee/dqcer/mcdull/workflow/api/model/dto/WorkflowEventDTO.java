package io.gitee.dqcer.mcdull.workflow.api.model.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 工作流事件回调载荷：workflow 通过统一契约投递给业务服务。
 *
 * @author dqcer
 */
@Data
public class WorkflowEventDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String eventType;

    private String appCode;

    private String aggregateId;

    private String payloadJson;
}
