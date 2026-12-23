package io.gitee.dqcer.mcdull.system.api.service.def;

import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.api.model.dto.StationMessageSendDTO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 站内信能力契约（业务服务 → system 同步发送，best-effort）。
 *
 * <p>重复发送由 {@code dataId} 幂等控制；发送失败不回滚业务主事务。</p>
 */
public interface StationMessageApiDef {

    @PostMapping(GlobalConstant.INNER_API + GlobalConstant.SYSTEM + "/message/remote/send")
    InnerResult<Boolean> send(@RequestBody @Valid StationMessageSendDTO dto);
}
