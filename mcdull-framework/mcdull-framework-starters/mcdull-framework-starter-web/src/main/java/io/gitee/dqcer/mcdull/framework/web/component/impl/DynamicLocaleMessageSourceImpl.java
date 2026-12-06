package io.gitee.dqcer.mcdull.framework.web.component.impl;

import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.spi.DynamicLocaleMessageSource;
import io.gitee.dqcer.mcdull.framework.spi.I18nMessageProvider;
import io.gitee.dqcer.mcdull.framework.web.transform.SpringContextHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.context.i18n.LocaleContextHolder;

import jakarta.annotation.Resource;
import org.springframework.util.StringUtils;

import java.text.MessageFormat;
import java.util.Locale;

/**
 * Dynamic Locale Message Source
 *
 * @author dqcer
 * @since 2023/12/27
 */
public class DynamicLocaleMessageSourceImpl implements DynamicLocaleMessageSource {

    protected Logger log = LoggerFactory.getLogger(getClass());

    @Resource
    private MessageSource messageSource;

    private volatile I18nMessageProvider i18nMessageProvider;

    private I18nMessageProvider getI18nMessageProvider() {
        I18nMessageProvider provider = i18nMessageProvider;
        if (provider == null) {
            try {
                provider = SpringContextHolder.getBean(I18nMessageProvider.class);
                i18nMessageProvider = provider;
            } catch (Exception e) {
                return null;
            }
        }
        return provider;
    }

    @Override
    public String getMessage(String languageStr, String code, Object[] args) {
        Locale locale = StringUtils.parseLocale(languageStr);
        return this.getMessage(code, args, locale);
    }

    private String getMessage(String code, Object[] args, Locale locale) {
        I18nMessageProvider provider = this.getI18nMessageProvider();
        if (provider != null) {
            try {
                String dbMessage = provider.getMessage("backend", locale, code);
                if (dbMessage == null) {
                    dbMessage = provider.getMessage("framework", locale, code);
                }
                if (dbMessage != null) {
                    return args == null ? dbMessage : new MessageFormat(dbMessage, locale).format(args);
                }
            } catch (Exception e) {
                LogHelp.info(log, "i18n database message unavailable, use properties. key: {}", code);
            }
        }
        try {
            return messageSource.getMessage(code, args, locale);
        } catch (NoSuchMessageException e) {
            LogHelp.info(log, "i18n key: {}",  code);
            if (args == null) {
                return code;
            }
            return MessageFormat.format(code, args);
        }
    }

    @Override
    public String getMessage(String code, Object[] args) {
        Locale locale = LocaleContextHolder.getLocale();
        return this.getMessage(code, args, locale);
    }

    @Override
    public String getMessage(String code) {
        return this.getMessage(code, null);
    }
}
