package io.gitee.dqcer.mcdull.system.core.web.service;

import io.gitee.dqcer.mcdull.common.audit.Audit;
import com.baomidou.mybatisplus.extension.repository.IRepository;
import io.gitee.dqcer.mcdull.system.core.model.bo.AuditActor;
import io.gitee.dqcer.mcdull.system.core.model.entity.BizAuditEntity;
import io.gitee.dqcer.mcdull.system.core.model.enums.OperationTypeEnum;

import java.util.Date;

/**
 * 业务审计写入契约。
 *
 * <p>查询与导出能力见 {@link IBizAuditQueryService}。
 */
public interface IBizAuditService extends IRepository<BizAuditEntity> {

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

    /** 兼容旧调用：操作人与目录码由当前上下文推导，待调用方迁移后移除 */
    <T extends Audit> void saveByAddEnum(String bizIndex, Integer bizId, T auditBean);

    <T extends Audit> void saveByUpdateEnum(String bizIndex, Integer bizId, T oldAuditBean, T newAuditBean);

    void saveByDeleteEnum(String bizIndex, Integer bizId, String reason);

    void saveByStatusEnum(String bizIndex, Integer bizId, boolean active, String reason);

    void saveByStatusEnum(String catalogCode, String bizIndex, Integer bizId, boolean active, String reason);
}
