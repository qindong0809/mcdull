package io.gitee.dqcer.mcdull.system.core.web.service;

import io.gitee.dqcer.mcdull.common.audit.Audit;
import io.gitee.dqcer.mcdull.system.core.model.command.AuditActor;
import io.gitee.dqcer.mcdull.system.core.model.command.AuditRecord;

/**
 * 业务审计写入契约。
 *
 * <p>查询与导出能力见 {@link IBizAuditQueryService}。
 */
public interface IBizAuditService {

    /** 统一写入口：以命令对象承载完整审计意图，进程内与跨服务共用 */
    Integer record(AuditRecord record);

    /** 显式操作人入口 */
    <T extends Audit> void saveByAddEnum(AuditActor actor, String catalogCode, String bizIndex, Integer bizId, T auditBean);

    <T extends Audit> void saveByUpdateEnum(AuditActor actor, String catalogCode, String bizIndex, Integer bizId,
                                            T oldAuditBean, T newAuditBean);

    void saveByDeleteEnum(AuditActor actor, String catalogCode, String bizIndex, Integer bizId, String reason);

    void saveByStatusEnum(AuditActor actor, String catalogCode, String bizIndex, Integer bizId,
                          boolean active, String reason);
}
