package io.gitee.dqcer.mcdull.system.core.web.service.administrator;

import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nLanguageQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nLanguageSaveDTO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.I18nLanguageVO;

import java.util.List;

public interface IAdminI18nLanguageService {

    PagedVO<I18nLanguageVO> queryPage(I18nLanguageQueryDTO dto);

    List<I18nLanguageVO> queryOptions();

    void save(I18nLanguageSaveDTO dto);

    void delete(List<Integer> idList);

    void setDefault(Integer id);
}
