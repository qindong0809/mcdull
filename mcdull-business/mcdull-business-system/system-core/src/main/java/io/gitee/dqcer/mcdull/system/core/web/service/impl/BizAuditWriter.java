package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import io.gitee.dqcer.mcdull.common.audit.AuditUtil;
import io.gitee.dqcer.mcdull.framework.base.storage.IMutableUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.system.core.model.command.AuditRecord;
import io.gitee.dqcer.mcdull.system.core.model.entity.BizAuditEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.BizAuditFieldEntity;
import io.gitee.dqcer.mcdull.system.core.web.mapper.BizAuditMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.IBizAuditFieldService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 审计写入器。
 *
 * <p>主表与字段明细在同一事务内落地。作为独立 Bean 承载事务，
 * 调用方无论从哪条路径进入都走 Spring 代理，消除 this 自调用绕过事务的问题。</p>
 */
@Component
public class BizAuditWriter {

    @Resource
    private BizAuditMapper bizAuditMapper;

    @Resource
    private IBizAuditFieldService bizAuditFieldService;

    @Transactional(rollbackFor = Exception.class)
    public Integer write(AuditRecord record) {
        this.validate(record);
        BizAuditEntity entity = this.toEntity(record);
        bizAuditMapper.insert(entity);
        this.insertAuditFieldList(record.getDiffList(), entity.getId());
        return entity.getId();
    }

    private void validate(AuditRecord record) {
        if (ObjectUtil.isNull(record)) {
            throw new IllegalArgumentException("audit record must not be null");
        }
        if (CharSequenceUtil.isBlank(record.getCatalogCode())) {
            throw new IllegalArgumentException("catalogCode must not be blank");
        }
        if (ObjectUtil.isNull(record.getBizId()) || CharSequenceUtil.isBlank(record.getBizIndex())) {
            throw new IllegalArgumentException("bizIndex and bizId must not be blank");
        }
        if (ObjectUtil.isNull(record.getActor())) {
            throw new IllegalArgumentException("audit actor must not be null");
        }
        if (ObjectUtil.isNull(record.getOperation())) {
            throw new IllegalArgumentException("operation must not be null");
        }
    }

    private BizAuditEntity toEntity(AuditRecord record) {
        BizAuditEntity entity = new BizAuditEntity();
        entity.setApplicationCode(record.getApplicationCode());
        entity.setCatalogCode(record.getCatalogCode());
        entity.setComment(record.getComment());
        entity.setOperationTime(record.getOperationTime());
        entity.setOperatorId(record.getActor().getUserId());
        entity.setOperator(record.getActor().getLoginName());
        entity.setOperation(record.getOperation().getCode());
        entity.setBizId(record.getBizId());
        entity.setBizIndex(record.getBizIndex());
        entity.setExt(record.getExt());
        entity.setTraceId(this.resolveTraceId(record));
        return entity;
    }

    private String resolveTraceId(AuditRecord record) {
        if (CharSequenceUtil.isNotBlank(record.getTraceId())) {
            return record.getTraceId();
        }
        IMutableUserSession session = UserContextHolder.writable();
        if (session != null && CharSequenceUtil.isNotBlank(session.getTraceId())) {
            return session.getTraceId();
        }
        return UUID.randomUUID().toString();
    }

    private void insertAuditFieldList(List<AuditUtil.FieldDiff> diffList, Integer bizAuditId) {
        if (CollUtil.isEmpty(diffList)) {
            return;
        }
        List<BizAuditFieldEntity> list = new ArrayList<>(diffList.size());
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
