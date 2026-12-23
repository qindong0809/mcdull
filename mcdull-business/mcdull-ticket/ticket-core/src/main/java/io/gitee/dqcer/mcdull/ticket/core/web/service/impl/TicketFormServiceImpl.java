package io.gitee.dqcer.mcdull.ticket.core.web.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.ticket.core.domain.TicketFormSchema;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketFormDefinitionDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.dto.TicketFormVersionDTO;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketFormDataEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketFormDefinitionEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketFormVersionEntity;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketFormDefinitionVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketFormSnapshotVO;
import io.gitee.dqcer.mcdull.ticket.core.model.vo.TicketFormVersionVO;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketFormDataMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketFormDefinitionMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketFormVersionMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.service.ITicketFormService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 表单定义、版本与历史回放服务实现。
 *
 * <p>一个命令只修改 TicketFormDefinition 聚合（含其不可变版本集合）；
 * 已发布版本冻结，任何再编辑必须生成新版本，保证历史工单表单可回放。</p>
 */
@Service
public class TicketFormServiceImpl implements ITicketFormService {

    private static final String STATUS_DRAFT = "DRAFT";
    private static final String STATUS_PUBLISHED = "PUBLISHED";

    @Resource
    private TicketFormDefinitionMapper definitionMapper;

    @Resource
    private TicketFormVersionMapper versionMapper;

    @Resource
    private TicketFormDataMapper formDataMapper;

    @Resource
    private TicketMapper ticketMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer saveDefinition(TicketFormDefinitionDTO dto) {
        String tenantId = currentTenantId();
        TicketFormDefinitionEntity entity;
        if (dto.getId() != null) {
            entity = requireDefinition(dto.getId(), tenantId);
        } else {
            if (definitionMapper.selectOne(Wrappers.<TicketFormDefinitionEntity>lambdaQuery()
                    .eq(TicketFormDefinitionEntity::getTenantId, tenantId)
                    .eq(TicketFormDefinitionEntity::getCode, dto.getCode())) != null) {
                throw new BusinessException("ticket.form.code.exists");
            }
            entity = new TicketFormDefinitionEntity();
            entity.setTenantId(tenantId);
            entity.setCode(dto.getCode());
            entity.setCurrentVersion(0);
        }
        entity.setName(dto.getName());
        if (entity.getId() == null) {
            definitionMapper.insert(entity);
        } else {
            definitionMapper.updateById(entity);
        }
        return entity.getId();
    }

    @Override
    public List<TicketFormDefinitionVO> listDefinitions() {
        return definitionMapper.selectList(Wrappers.<TicketFormDefinitionEntity>lambdaQuery()
                        .eq(TicketFormDefinitionEntity::getTenantId, currentTenantId())
                        .orderByAsc(TicketFormDefinitionEntity::getCreatedTime))
                .stream()
                .map(e -> BeanUtil.toBean(e, TicketFormDefinitionVO.class))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer saveVersion(TicketFormVersionDTO dto) {
        String tenantId = currentTenantId();
        TicketFormDefinitionEntity definition = requireDefinition(dto.getDefinitionId(), tenantId);
        boolean publish = Boolean.TRUE.equals(dto.getPublish());
        TicketFormSchema.assertValidSchema(dto.getJsonSchema());

        if (!publish && dto.getVersionId() != null) {
            TicketFormVersionEntity draft = versionMapper.selectOne(Wrappers.<TicketFormVersionEntity>lambdaQuery()
                    .eq(TicketFormVersionEntity::getId, dto.getVersionId())
                    .eq(TicketFormVersionEntity::getTenantId, tenantId)
                    .eq(TicketFormVersionEntity::getStatus, STATUS_DRAFT));
            if (draft == null) {
                throw new BusinessException("ticket.form.version.immutable");
            }
            draft.setJsonSchema(dto.getJsonSchema());
            versionMapper.updateById(draft);
            return draft.getId();
        }

        TicketFormVersionEntity version = new TicketFormVersionEntity();
        version.setTenantId(tenantId);
        version.setDefinitionId(definition.getId());
        version.setVersion(definition.getCurrentVersion() + 1);
        version.setJsonSchema(dto.getJsonSchema());
        version.setStatus(publish ? STATUS_PUBLISHED : STATUS_DRAFT);
        versionMapper.insert(version);
        if (publish) {
            definition.setCurrentVersion(version.getVersion());
            definitionMapper.updateById(definition);
        }
        return version.getId();
    }

    @Override
    public List<TicketFormVersionVO> listVersions(Integer definitionId) {
        requireDefinition(definitionId, currentTenantId());
        return versionMapper.selectList(Wrappers.<TicketFormVersionEntity>lambdaQuery()
                        .eq(TicketFormVersionEntity::getTenantId, currentTenantId())
                        .eq(TicketFormVersionEntity::getDefinitionId, definitionId)
                        .orderByDesc(TicketFormVersionEntity::getVersion))
                .stream()
                .map(e -> BeanUtil.toBean(e, TicketFormVersionVO.class))
                .collect(Collectors.toList());
    }

    @Override
    public TicketFormVersionVO getVersion(Integer versionId) {
        TicketFormVersionEntity entity = versionMapper.selectOne(Wrappers.<TicketFormVersionEntity>lambdaQuery()
                .eq(TicketFormVersionEntity::getId, versionId)
                .eq(TicketFormVersionEntity::getTenantId, currentTenantId())
                );
        if (entity == null) {
            throw new BusinessException("ticket.form.version.not.found");
        }
        return BeanUtil.toBean(entity, TicketFormVersionVO.class);
    }

    @Override
    public TicketFormSnapshotVO getTicketFormSnapshot(Integer ticketId) {
        String tenantId = currentTenantId();
        TicketEntity ticket = ticketMapper.selectOne(Wrappers.<TicketEntity>lambdaQuery()
                .eq(TicketEntity::getId, ticketId)
                .eq(TicketEntity::getTenantId, tenantId)
                );
        if (ticket == null) {
            throw new BusinessException("ticket.not.found");
        }
        TicketFormDataEntity data = formDataMapper.selectOne(Wrappers.<TicketFormDataEntity>lambdaQuery()
                .eq(TicketFormDataEntity::getTenantId, tenantId)
                .eq(TicketFormDataEntity::getTicketId, ticketId));
        TicketFormSnapshotVO vo = new TicketFormSnapshotVO();
        vo.setTicketId(ticketId);
        vo.setFormVersionId(ticket.getFormVersionId());
        if (data != null) {
            vo.setSchemaSnapshot(data.getSchemaSnapshot());
            vo.setTypedDataJson(data.getTypedDataJson());
        } else {
            vo.setSchemaSnapshot(TicketFormSchema.emptySchema());
            vo.setTypedDataJson("{}");
        }
        TicketFormVersionEntity version = versionMapper.selectById(ticket.getFormVersionId());
        if (version != null) {
            vo.setVersion(version.getVersion());
        }
        return vo;
    }

    private TicketFormDefinitionEntity requireDefinition(Integer id, String tenantId) {
        TicketFormDefinitionEntity entity = definitionMapper.selectOne(Wrappers.<TicketFormDefinitionEntity>lambdaQuery()
                .eq(TicketFormDefinitionEntity::getId, id)
                .eq(TicketFormDefinitionEntity::getTenantId, tenantId)
                );
        if (entity == null) {
            throw new BusinessException("ticket.form.definition.not.found");
        }
        return entity;
    }

    private String currentTenantId() {
        Integer tenantId = UserContextHolder.current().getTenantId();
        if (tenantId == null) {
            throw new BusinessException("ticket.tenant.context.missing");
        }
        return String.valueOf(tenantId);
    }
}
