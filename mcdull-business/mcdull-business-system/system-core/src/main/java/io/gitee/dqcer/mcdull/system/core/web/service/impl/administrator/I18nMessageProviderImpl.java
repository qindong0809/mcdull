package io.gitee.dqcer.mcdull.system.core.web.service.impl.administrator;

import io.gitee.dqcer.mcdull.framework.spi.I18nMessageProvider;
import io.gitee.dqcer.mcdull.system.core.util.administrator.I18nLanguageUtil;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminI18nMessageService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Map;

@Service
public class I18nMessageProviderImpl implements I18nMessageProvider {

    @Resource
    private IAdminI18nMessageService messageService;

    @Override
    public String getMessage(String scope, Locale locale, String key) {
        String languageCode = I18nLanguageUtil.toDbCode(locale);
        if (languageCode == null) {
            return null;
        }
        Map<String, String> bundle = messageService.getBundle(scope, languageCode);
        return bundle.get(key);
    }

    @Override
    public void refresh() {
        messageService.cleanCache();
    }
}
