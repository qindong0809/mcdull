package io.gitee.dqcer.mcdull.system.api.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 站内信远程发送入参（跨服务契约，V2.2 第 13.3 节）。
 *
 * <p>{@code dataId} 由调用方提供幂等键，system 侧据此做重复通知幂等。</p>
 */
@Data
public class StationMessageSendDTO implements DTO {

    @NotNull(message = "system.message.receiver.required")
    private Integer receiverUserId;

    @NotBlank(message = "system.message.dataId.required")
    private String dataId;

    @NotBlank(message = "system.message.title.required")
    private String title;

    private String content;

    /** 1=站内信；默认 1 */
    private Integer messageType;
}
