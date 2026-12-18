package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.StrUtil;
import io.gitee.dqcer.mcdull.common.audit.Audit;
import io.gitee.dqcer.mcdull.common.audit.AuditUtil;
import io.gitee.dqcer.mcdull.common.enums.ApplicationCode;
import io.gitee.dqcer.mcdull.framework.base.storage.IUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.IMutableUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.system.api.constants.AuditCatalogCode;
import io.gitee.dqcer.mcdull.system.core.model.command.AuditActor;
import io.gitee.dqcer.mcdull.system.core.model.command.AuditRecord;
import io.gitee.dqcer.mcdull.system.core.model.enums.OperationTypeEnum;
import io.gitee.dqcer.mcdull.system.core.web.service.IBizAuditService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * 业务审计写入服务。
 *
 * <p>只依赖 Mapper 与审计字段服务，不反向依赖 User / Menu / CommonManager，
 * 供所有 CRUD Service 注入写审计而不形成循环。
 */
@Service
public class BizAuditServiceImpl implements IBizAuditService {

    @Resource
    private BizAuditWriter bizAuditWriter;

    @Override
    public Integer record(AuditRecord record) {
        return bizAuditWriter.write(record);
    }

    @Override
    public Integer insert(String applicationCode, String catalogCode, OperationTypeEnum operationTypeEnum,
                          String bizIndex, Integer bizId, String comment, AuditActor actor, Date operationTime, String ext) {
        AuditRecord record = AuditRecord.builder()
                .applicationCode(applicationCode)
                .catalogCode(catalogCode)
                .operation(operationTypeEnum)
                .bizIndex(bizIndex)
                .bizId(bizId)
                .comment(comment)
                .actor(actor)
                .operationTime(operationTime)
                .ext(ext)
                .build();
        return bizAuditWriter.write(record);
    }

    @Override
    public <T extends Audit> void saveByAddEnum(String bizIndex, Integer bizId, T auditBean) {
        this.saveByAddEnum(this.currentAuditActor(), this.currentCatalogCode(), bizIndex, bizId, auditBean);
    }

    @Override
    public <T extends Audit> void saveByAddEnum(AuditActor actor, String catalogCode, String bizIndex,
                                                Integer bizId, T auditBean) {
        this.common(ApplicationCode.SYSTEM.getCode(), catalogCode, OperationTypeEnum.ADD,
                bizIndex, bizId, null, auditBean, null, actor);
    }

    @Override
    public <T extends Audit> void saveByUpdateEnum(String bizIndex, Integer bizId, T oldAuditBean, T newAuditBean) {
        this.saveByUpdateEnum(this.currentAuditActor(), this.currentCatalogCode(), bizIndex, bizId, oldAuditBean, newAuditBean);
    }

    @Override
    public <T extends Audit> void saveByUpdateEnum(AuditActor actor, String catalogCode, String bizIndex,
                                                   Integer bizId, T oldAuditBean, T newAuditBean) {
        this.common(ApplicationCode.SYSTEM.getCode(), catalogCode, OperationTypeEnum.UPDATE,
                bizIndex, bizId, oldAuditBean, newAuditBean, null, actor);
    }

    @Override
    public void saveByDeleteEnum(String bizIndex, Integer bizId, String reason) {
        this.saveByDeleteEnum(this.currentAuditActor(), this.currentCatalogCode(), bizIndex, bizId, reason);
    }

    @Override
    public void saveByDeleteEnum(AuditActor actor, String catalogCode, String bizIndex, Integer bizId, String reason) {
        this.common(ApplicationCode.SYSTEM.getCode(), catalogCode, OperationTypeEnum.DELETE,
                bizIndex, bizId, null, null, reason, actor);
    }

    @Override
    public void saveByStatusEnum(AuditActor actor, String catalogCode, String bizIndex, Integer bizId,
                                 boolean active, String reason) {
        this.common(ApplicationCode.SYSTEM.getCode(), catalogCode,
                active ? OperationTypeEnum.ENABLE : OperationTypeEnum.DISABLE,
                bizIndex, bizId, null, null, reason, actor);
    }

    private <T extends Audit> void common(String applicationCode, String catalogCode, OperationTypeEnum typeEnum,
                                          String bizIndex, Integer bizId, T oldAuditBean, T newAuditBean, String reason,
                                          AuditActor actor) {
        String comment = StrUtil.EMPTY;
        List<AuditUtil.FieldDiff> diffList = List.of();
        if (typeEnum == OperationTypeEnum.UPDATE) {
            diffList = AuditUtil.compare(oldAuditBean, newAuditBean);
            comment = AuditUtil.compareStr(diffList, true);
        } else if (typeEnum == OperationTypeEnum.ADD) {
            diffList = AuditUtil.compare(newAuditBean);
            comment = AuditUtil.compareStr(diffList, false);
        } else if (typeEnum == OperationTypeEnum.DELETE
                || typeEnum == OperationTypeEnum.DISABLE
                || typeEnum == OperationTypeEnum.ENABLE) {
            comment = reason;
        }
        AuditRecord record = AuditRecord.builder()
                .applicationCode(applicationCode)
                .catalogCode(catalogCode)
                .operation(typeEnum)
                .bizIndex(bizIndex)
                .bizId(bizId)
                .comment(comment)
                .actor(actor)
                .operationTime(new Date())
                .diffList(diffList)
                .build();
        bizAuditWriter.write(record);
    }

    private AuditActor currentAuditActor() {
        IUserSession session = UserContextHolder.current();
        if (session == null || StrUtil.isBlank(session.getLoginName())) {
            return AuditActor.system();
        }
        Integer userId = Convert.toInt(session.getUserId(), AuditActor.SYSTEM_USER_ID);
        return AuditActor.of(userId, session.getLoginName());
    }

    private String currentCatalogCode() {
        IMutableUserSession session = UserContextHolder.writable();
        if (session != null && CharSequenceUtil.isNotBlank(session.getPermissionCode())) {
            return session.getPermissionCode();
        }
        return AuditCatalogCode.SYSTEM;
    }
}
