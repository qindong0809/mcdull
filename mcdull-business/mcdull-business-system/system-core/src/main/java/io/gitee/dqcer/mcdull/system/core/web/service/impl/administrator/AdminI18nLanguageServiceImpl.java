package io.gitee.dqcer.mcdull.system.core.web.service.impl.administrator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.gitee.dqcer.mcdull.framework.base.util.PageUtil;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.framework.mysql.basic.BasicCurdServiceImpl;
import io.gitee.dqcer.mcdull.framework.mysql.util.LogicCheckUtil;
import io.gitee.dqcer.mcdull.system.core.model.audit.administrator.AdminI18nAudit;
import io.gitee.dqcer.mcdull.system.core.model.convert.administrator.AdminI18nConvert;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nLanguageQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nLanguageSaveDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.administrator.AdminI18nLanguageEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.I18nLanguageVO;
import io.gitee.dqcer.mcdull.system.core.web.mapper.administrator.AdminI18nLanguageMapper;
import io.gitee.dqcer.mcdull.system.api.constants.AuditCatalogCode;
import io.gitee.dqcer.mcdull.system.core.web.service.IBizAuditService;
import io.gitee.dqcer.mcdull.system.core.web.support.AuditActorProvider;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminI18nLanguageService;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminI18nMessageService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class AdminI18nLanguageServiceImpl
        extends BasicCurdServiceImpl<AdminI18nLanguageMapper, AdminI18nLanguageEntity>
        implements IAdminI18nLanguageService {

    @Resource
    private IBizAuditService bizAuditService;

    @Resource
    private IAdminI18nMessageService i18nMessageService;

    @Transactional(readOnly = true)
    @Override
    public PagedVO<I18nLanguageVO> queryPage(I18nLanguageQueryDTO dto) {
        LambdaQueryWrapper<AdminI18nLanguageEntity> query = Wrappers.lambdaQuery();
        String keyword = dto.getSearchWord();
        if (StringUtils.hasText(keyword)) {
            query.and(item -> item.like(AdminI18nLanguageEntity::getLanguageCode, keyword)
                    .or().like(AdminI18nLanguageEntity::getLanguageName, keyword));
        }
        query.orderByAsc(AdminI18nLanguageEntity::getSort);
        Page<AdminI18nLanguageEntity> page = baseMapper.selectPage(new Page<>(dto.getPageNum(), dto.getPageSize()), query);
        List<I18nLanguageVO> list = page.getRecords().stream().map(AdminI18nConvert::toVO).collect(Collectors.toList());
        return PageUtil.toPage(list, page);
    }

    @Transactional(readOnly = true)
    @Override
    public List<I18nLanguageVO> queryOptions() {
        LambdaQueryWrapper<AdminI18nLanguageEntity> query = Wrappers.lambdaQuery();
        query.eq(AdminI18nLanguageEntity::getInactive, false).orderByAsc(AdminI18nLanguageEntity::getSort);
        List<AdminI18nLanguageEntity> list = baseMapper.selectList(query);
        if (CollectionUtils.isEmpty(list)) {
            return Collections.emptyList();
        }
        return list.stream().map(AdminI18nConvert::toVO).collect(Collectors.toList());
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void save(I18nLanguageSaveDTO dto) {
        Integer id = dto.getId();
        String languageCode = dto.getLanguageCode();
        List<AdminI18nLanguageEntity> all = baseMapper.selectList(null);
        if (id == null) {
            LogicCheckUtil.validNameExist(null, languageCode, all,
                    entity -> languageCode.equals(entity.getLanguageCode()));
        } else {
            LogicCheckUtil.validNameExist(id, languageCode, all,
                    entity -> !id.equals(entity.getId()) && languageCode.equals(entity.getLanguageCode()));
        }
        AdminI18nLanguageEntity entity = AdminI18nConvert.toEntity(dto);
        if (Boolean.TRUE.equals(entity.getIsDefault())) {
            clearOtherDefault(id);
        }
        AdminI18nAudit oldAudit = id == null ? null : buildAudit(baseMapper.selectById(id));
        if (id == null) {
            baseMapper.insert(entity);
            bizAuditService.saveByAddEnum(AuditActorProvider.current(), AuditCatalogCode.PLATFORM_I18N,
                    entity.getLanguageName(), entity.getId(), buildAudit(entity));
        } else {
            baseMapper.updateById(entity);
            bizAuditService.saveByUpdateEnum(AuditActorProvider.current(), AuditCatalogCode.PLATFORM_I18N,
                    entity.getLanguageName(), id, oldAudit, buildAudit(entity));
        }
        i18nMessageService.cleanCache();
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void delete(List<Integer> idList) {
        List<AdminI18nLanguageEntity> list = baseMapper.selectBatchIds(idList);
        if (CollectionUtils.isEmpty(list) || list.size() != idList.size()) {
            LogicCheckUtil.throwDataNotExistException(idList);
        }
        for (AdminI18nLanguageEntity entity : list) {
            if (Boolean.TRUE.equals(entity.getIsDefault())) {
                throw new IllegalArgumentException("默认语言不能删除");
            }
        }
        baseMapper.deleteBatchIds(idList);
        list.forEach(entity -> bizAuditService.saveByDeleteEnum(AuditActorProvider.current(), AuditCatalogCode.PLATFORM_I18N,
                entity.getLanguageName(), entity.getId(), null));
        i18nMessageService.cleanCache();
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void setDefault(Integer id) {
        AdminI18nLanguageEntity entity = baseMapper.selectById(id);
        if (Objects.isNull(entity)) {
            LogicCheckUtil.throwDataNotExistException(id);
        }
        AdminI18nAudit oldAudit = buildAudit(entity);
        clearOtherDefault(null);
        AdminI18nLanguageEntity update = new AdminI18nLanguageEntity();
        update.setId(id);
        update.setIsDefault(true);
        baseMapper.updateById(update);
        bizAuditService.saveByUpdateEnum(AuditActorProvider.current(), AuditCatalogCode.PLATFORM_I18N,
                entity.getLanguageName(), id, oldAudit, buildAudit(baseMapper.selectById(id)));
        i18nMessageService.cleanCache();
    }

    private void clearOtherDefault(Integer exceptId) {
        LambdaUpdateWrapper<AdminI18nLanguageEntity> update = Wrappers.lambdaUpdate();
        update.set(AdminI18nLanguageEntity::getIsDefault, false);
        if (exceptId != null) {
            update.ne(AdminI18nLanguageEntity::getId, exceptId);
        }
        baseMapper.update(null, update);
    }

    private AdminI18nAudit buildAudit(AdminI18nLanguageEntity entity) {
        if (entity == null) {
            return null;
        }
        AdminI18nAudit audit = new AdminI18nAudit();
        audit.setLanguageCode(entity.getLanguageCode());
        audit.setLanguageName(entity.getLanguageName());
        audit.setPublish(entity.getIsDefault());
        return audit;
    }
}
