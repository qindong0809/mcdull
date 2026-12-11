package io.gitee.dqcer.mcdull.system.api.service.fallback;

import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.api.model.dto.AuditRecordQueryDTO;
import io.gitee.dqcer.mcdull.system.api.model.dto.AuditRecordSaveDTO;
import io.gitee.dqcer.mcdull.system.api.model.vo.AuditRecordVO;
import io.gitee.dqcer.mcdull.system.api.service.AuditApi;
import lombok.extern.slf4j.Slf4j;

/**
 * 审计远程调用降级。
 * <p>类型由 {@code @RpcClient(fallback = ...)} 引用，实例由 system-starter 注册。</p>
 *
 * @author dqcer
 */
@Slf4j
public class AuditApiFallback implements AuditApi {

    @Override
    public InnerResult<Integer> save(AuditRecordSaveDTO dto) {
        LogHelp.error(log, "AuditApiFallback#save: bizType={}, bizId={}", dto.getBizTypeCode(), dto.getBizId());
        return InnerResult.hystrixFallBack();
    }

    @Override
    public InnerResult<PagedVO<AuditRecordVO>> queryPage(AuditRecordQueryDTO dto) {
        LogHelp.error(log, "AuditApiFallback#queryPage: bizType={}", dto.getBizTypeCode());
        return InnerResult.hystrixFallBack();
    }
}
