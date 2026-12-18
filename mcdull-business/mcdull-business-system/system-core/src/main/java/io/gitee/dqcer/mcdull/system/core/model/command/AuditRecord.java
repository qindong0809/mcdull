package io.gitee.dqcer.mcdull.system.core.model.command;

import io.gitee.dqcer.mcdull.common.audit.AuditUtil;
import io.gitee.dqcer.mcdull.system.core.model.command.AuditActor;
import io.gitee.dqcer.mcdull.system.core.model.enums.OperationTypeEnum;
import lombok.Builder;
import lombok.Getter;

import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * 审计写入命令。
 *
 * <p>把「谁在何时对哪个业务对象做了什么、改了哪些字段」作为一个整体表达，
 * 让进程内用例与跨服务上报共用同一份写入意图，避免散装参数在两条路径上产生不同形状的数据。</p>
 *
 * <p>留在 system-core 而非 system-api：operation 使用 {@link OperationTypeEnum}，
 * 其 {@code IEnum} 契约位于 framework-api-web，下沉到 system-api 会破坏后者的窄依赖。</p>
 */
@Getter
@Builder
public final class AuditRecord {

    private final String applicationCode;

    private final String catalogCode;

    private final OperationTypeEnum operation;

    private final String bizIndex;

    private final Integer bizId;

    private final String comment;

    private final AuditActor actor;

    private final Date operationTime;

    private final String traceId;

    private final String ext;

    private final List<AuditUtil.FieldDiff> diffList;

    public List<AuditUtil.FieldDiff> getDiffList() {
        return diffList == null ? Collections.emptyList() : Collections.unmodifiableList(diffList);
    }
}
