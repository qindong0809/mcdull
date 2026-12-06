package io.gitee.dqcer.mcdull.system.core.model.convert.administrator;

import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nLanguageSaveDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nMessageSaveDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.administrator.AdminI18nLanguageEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.administrator.AdminI18nMessageEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.I18nLanguageVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.I18nMessageVO;

public final class AdminI18nConvert {

    private AdminI18nConvert() {
    }

    public static AdminI18nLanguageEntity toEntity(I18nLanguageSaveDTO dto) {
        if (dto == null) {
            return null;
        }
        AdminI18nLanguageEntity entity = new AdminI18nLanguageEntity();
        entity.setId(dto.getId());
        entity.setLanguageCode(dto.getLanguageCode());
        entity.setLanguageName(dto.getLanguageName());
        entity.setSort(dto.getSort());
        entity.setDescription(dto.getDescription());
        entity.setIsDefault(Boolean.TRUE.equals(dto.getIsDefault()));
        entity.setInactive(Boolean.TRUE.equals(dto.getInactive()));
        return entity;
    }

    public static I18nLanguageVO toVO(AdminI18nLanguageEntity entity) {
        if (entity == null) {
            return null;
        }
        I18nLanguageVO vo = new I18nLanguageVO();
        vo.setId(entity.getId());
        vo.setLanguageCode(entity.getLanguageCode());
        vo.setLanguageName(entity.getLanguageName());
        vo.setSort(entity.getSort());
        vo.setDescription(entity.getDescription());
        vo.setIsDefault(Boolean.TRUE.equals(entity.getIsDefault()));
        vo.setInactive(Boolean.TRUE.equals(entity.getInactive()));
        vo.setCreatedTime(entity.getCreatedTime());
        return vo;
    }

    public static AdminI18nMessageEntity toEntity(I18nMessageSaveDTO dto) {
        if (dto == null) {
            return null;
        }
        AdminI18nMessageEntity entity = new AdminI18nMessageEntity();
        entity.setId(dto.getId());
        entity.setScope(dto.getScope());
        entity.setApplicationCode(dto.getApplicationCode());
        entity.setKeyCode(dto.getKeyCode());
        entity.setMessageJson(dto.getMessageJson());
        entity.setPublish(Boolean.TRUE.equals(dto.getPublish()));
        entity.setInactive(Boolean.TRUE.equals(dto.getInactive()));
        return entity;
    }

    public static I18nMessageVO toVO(AdminI18nMessageEntity entity) {
        if (entity == null) {
            return null;
        }
        I18nMessageVO vo = new I18nMessageVO();
        vo.setId(entity.getId());
        vo.setScope(entity.getScope());
        vo.setApplicationCode(entity.getApplicationCode());
        vo.setKeyCode(entity.getKeyCode());
        vo.setMessageJson(entity.getMessageJson());
        vo.setPublish(Boolean.TRUE.equals(entity.getPublish()));
        vo.setInactive(Boolean.TRUE.equals(entity.getInactive()));
        vo.setUpdatedTime(entity.getUpdatedTime());
        return vo;
    }
}
