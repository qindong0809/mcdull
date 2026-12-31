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

    /**
     * 归属租户 ID（字符串，对齐 tenant_id varchar(40)）。
     * 由 workflow relay 随内部回调透传，供接收端在可信 Same-Token 通道下建立租户上下文。
     */
    private String tenantId;

    private String appCode;

    private String aggregateId;

    private String payloadJson;
}
