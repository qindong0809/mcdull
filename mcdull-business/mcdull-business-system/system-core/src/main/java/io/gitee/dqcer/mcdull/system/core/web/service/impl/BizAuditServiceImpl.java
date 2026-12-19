package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cn.hutool.core.util.StrUtil;
import io.gitee.dqcer.mcdull.common.audit.Audit;
import io.gitee.dqcer.mcdull.common.audit.AuditUtil;
import io.gitee.dqcer.mcdull.common.enums.ApplicationCode;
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
    public <T extends Audit> void saveByAddEnum(AuditActor actor, String catalogCode, String bizIndex,
                                                Integer bizId, T auditBean) {
        this.common(ApplicationCode.SYSTEM.getCode(), catalogCode, OperationTypeEnum.ADD,
                bizIndex, bizId, null, auditBean, null, actor);
    }

    @Override
    public <T extends Audit> void saveByUpdateEnum(AuditActor actor, String catalogCode, String bizIndex,
                                                   Integer bizId, T oldAuditBean, T newAuditBean) {
        this.common(ApplicationCode.SYSTEM.getCode(), catalogCode, OperationTypeEnum.UPDATE,
                bizIndex, bizId, oldAuditBean, newAuditBean, null, actor);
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
}
