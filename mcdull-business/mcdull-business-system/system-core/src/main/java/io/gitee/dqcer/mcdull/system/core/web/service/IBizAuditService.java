package io.gitee.dqcer.mcdull.system.core.web.service;

import io.gitee.dqcer.mcdull.common.audit.Audit;
import io.gitee.dqcer.mcdull.system.core.model.command.AuditActor;
import io.gitee.dqcer.mcdull.system.core.model.command.AuditRecord;
import io.gitee.dqcer.mcdull.system.core.model.enums.OperationTypeEnum;

import java.util.Date;

/**
 * 业务审计写入契约。
 *
 * <p>查询与导出能力见 {@link IBizAuditQueryService}。
 */
public interface IBizAuditService {

    /** 统一写入口：以命令对象承载完整审计意图，进程内与跨服务共用 */
    Integer record(AuditRecord record);

    /** 带应用编码的上报入口（供跨服务审计使用） */
    Integer insert(String applicationCode, String catalogCode, OperationTypeEnum operationTypeEnum,
                   String bizIndex, Integer bizId, String comment, AuditActor actor, Date operationTime, String ext);

    /** 显式操作人入口 */
    <T extends Audit> void saveByAddEnum(AuditActor actor, String catalogCode, String bizIndex, Integer bizId, T auditBean);

    <T extends Audit> void saveByUpdateEnum(AuditActor actor, String catalogCode, String bizIndex, Integer bizId,
                                            T oldAuditBean, T newAuditBean);

    void saveByDeleteEnum(AuditActor actor, String catalogCode, String bizIndex, Integer bizId, String reason);

    void saveByStatusEnum(AuditActor actor, String catalogCode, String bizIndex, Integer bizId,
                          boolean active, String reason);

    /**
     * 兼容旧调用：操作人与目录码由当前上下文推导。
     *
     * @deprecated 所有调用方已迁移到显式操作人入口；该重载静默兜底为 system 目录，
     *             会掩盖审计归类错误，将在后续版本移除。改用 {@link #saveByAddEnum(AuditActor, String, String, Integer, Audit)}。
     */
    @Deprecated(forRemoval = true)
    <T extends Audit> void saveByAddEnum(String bizIndex, Integer bizId, T auditBean);

    /**
     * @deprecated 改用 {@link #saveByUpdateEnum(AuditActor, String, String, Integer, Audit, Audit)}。
     */
    @Deprecated(forRemoval = true)
    <T extends Audit> void saveByUpdateEnum(String bizIndex, Integer bizId, T oldAuditBean, T newAuditBean);

    /**
     * @deprecated 改用 {@link #saveByDeleteEnum(AuditActor, String, String, Integer, String)}。
     */
    @Deprecated(forRemoval = true)
    void saveByDeleteEnum(String bizIndex, Integer bizId, String reason);
}
