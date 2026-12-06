package io.gitee.dqcer.mcdull.system.core.web.service.administrator;

import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nImportConfirmDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nMessageQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nMessageSaveDTO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.I18nImportPreviewVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.I18nMessageVO;

import java.util.List;
import java.util.Map;

public interface IAdminI18nMessageService {

    PagedVO<I18nMessageVO> queryPage(I18nMessageQueryDTO dto);

    Map<String, String> getBundle(String scope, String languageCode);

    void save(I18nMessageSaveDTO dto);

    void delete(List<Integer> idList);

    void publish(List<Integer> idList, Boolean publish);

    void cleanCache();

    I18nImportPreviewVO previewFrontend(String applicationCode, String languageCode, byte[] content);

    I18nImportPreviewVO previewBackend(String applicationCode, String fileName, byte[] content);

    I18nImportPreviewVO previewZip(byte[] content);

    I18nImportPreviewVO confirmImport(I18nImportConfirmDTO dto);

    byte[] exportZip(I18nMessageQueryDTO query);
}
