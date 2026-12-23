package io.gitee.dqcer.mcdull.system.core.web.def;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.api.model.dto.StationMessageSendDTO;
import io.gitee.dqcer.mcdull.system.api.service.StationMessageApi;
import io.gitee.dqcer.mcdull.system.core.model.enums.MessageTypeEnum;
import io.gitee.dqcer.mcdull.system.core.web.service.IMessageService;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Primary;
import org.springframework.web.bind.annotation.RestController;

/**
 * 站内信能力实现（复用 system 现有 sys_message 与幂等查询）。
 *
 * <p>{@code @Primary}：单体模式优先本地实现；{@code @RestController}：微服务模式暴露 HTTP 供 Feign 调用。</p>
 */
@Primary
@RestController
public class StationMessageApiDefImpl implements StationMessageApi {

    @Resource
    private IMessageService messageService;

    @Override
    public InnerResult<Boolean> send(StationMessageSendDTO dto) {
        if (messageService.getByUserId(dto.getReceiverUserId(), dto.getDataId())) {
            return InnerResult.success(true);
        }
        MessageTypeEnum typeEnum = Integer.valueOf(2).equals(dto.getMessageType())
                ? MessageTypeEnum.ORDER : MessageTypeEnum.MAIL;
        messageService.insert(typeEnum, dto.getReceiverUserId(), dto.getDataId(), dto.getTitle(), dto.getContent());
        return InnerResult.success(true);
    }
}
