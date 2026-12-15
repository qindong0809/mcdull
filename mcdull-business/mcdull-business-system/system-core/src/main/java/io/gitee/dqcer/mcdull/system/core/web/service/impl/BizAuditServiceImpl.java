package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import io.gitee.dqcer.mcdull.common.audit.Audit;
import io.gitee.dqcer.mcdull.common.audit.AuditUtil;
import io.gitee.dqcer.mcdull.common.enums.ApplicationCode;
import io.gitee.dqcer.mcdull.framework.base.storage.IUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.IMutableUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.framework.mysql.basic.BasicCurdServiceImpl;
import io.gitee.dqcer.mcdull.system.api.constants.AuditCatalogCode;
import io.gitee.dqcer.mcdull.system.core.model.bo.AuditActor;
import io.gitee.dqcer.mcdull.system.core.model.entity.BizAuditEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.BizAuditFieldEntity;
import io.gitee.dqcer.mcdull.system.core.model.enums.OperationTypeEnum;
import io.gitee.dqcer.mcdull.system.core.web.mapper.BizAuditMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.IBizAuditFieldService;
import io.gitee.dqcer.mcdull.system.core.web.service.IBizAuditService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * 业务审计写入服务。
 *
 * <p>只依赖 Mapper 与审计字段服务，不反向依赖 User / Menu / CommonManager，
 * 供所有 CRUD Service 注入写审计而不形成循环。
 */
@Service
public class BizAuditServiceImpl extends BasicCurdServiceImpl<BizAuditMapper, BizAuditEntity> implements IBizAuditService {

    @Resource
    private IBizAuditFieldService bizAuditFieldService;

    @Transactional(rollbackFor = Exception.class)
    @Override
    public Integer insert(String applicationCode, String catalogCode, OperationTypeEnum operationTypeEnum,
                          String bizIndex, Integer bizId, String comment, AuditActor actor, Date operationTime, String ext) {
        BizAuditEntity entity = new BizAuditEntity();
        entity.setApplicationCode(applicationCode);
        entity.setCatalogCode(catalogCode);
        entity.setComment(comment);
        entity.setOperationTime(operationTime);
        entity.setOperatorId(actor.getUserId());
        entity.setOperator(actor.getLoginName());
        entity.setOperation(operationTypeEnum.getCode());
        entity.setBizId(bizId);
        entity.setBizIndex(bizIndex);
        entity.setExt(ext);
        entity.setTraceId(this.currentTraceId());
        super.save(entity);
        return entity.getId();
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
    public void saveByStatusEnum(String bizIndex, Integer bizId, boolean active, String reason) {
        this.saveByStatusEnum(this.currentAuditActor(), this.currentCatalogCode(), bizIndex, bizId, active, reason);
    }

    @Override
    public void saveByStatusEnum(String catalogCode, String bizIndex, Integer bizId, boolean active, String reason) {
        this.saveByStatusEnum(this.currentAuditActor(), catalogCode, bizIndex, bizId, active, reason);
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
        if (CharSequenceUtil.isBlank(catalogCode)) {
            throw new IllegalArgumentException("catalogCode must not be blank");
        }
        if (ObjectUtil.isNull(bizId) || CharSequenceUtil.isBlank(bizIndex)) {
            throw new IllegalArgumentException();
        }
        if (ObjectUtil.isNull(actor)) {
            throw new IllegalArgumentException("audit actor must not be null");
        }
        String comment = StrUtil.EMPTY;
        List<AuditUtil.FieldDiff> diffList = new ArrayList<>();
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
        Integer bizAuditId = this.insert(applicationCode, catalogCode, typeEnum, bizIndex, bizId,
                comment, actor, new Date(), null);
        if (CollUtil.isNotEmpty(diffList)) {
            this.insertAuditFieldList(diffList, bizAuditId);
        }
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

    private String currentTraceId() {
        IMutableUserSession session = UserContextHolder.writable();
        if (session != null && CharSequenceUtil.isNotBlank(session.getTraceId())) {
            return session.getTraceId();
        }
        return UUID.randomUUID().toString();
    }

    private void insertAuditFieldList(List<AuditUtil.FieldDiff> diffList, Integer bizAuditId) {
        List<BizAuditFieldEntity> list = new ArrayList<>();
        for (AuditUtil.FieldDiff fieldDiff : diffList) {
            BizAuditFieldEntity auditField = new BizAuditFieldEntity();
            auditField.setBizAuditId(bizAuditId);
            auditField.setFieldName(fieldDiff.getFieldName());
            auditField.setOldValue(fieldDiff.getBeforeValue());
            auditField.setNewValue(fieldDiff.getAfterValue());
            auditField.setSortOrder(fieldDiff.getSortOrder());
            list.add(auditField);
        }
        bizAuditFieldService.saveBatch(list, list.size());
    }
}
