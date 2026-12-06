package io.gitee.dqcer.mcdull.framework.web.config;

import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.spi.DynamicLocaleMessageSource;
import io.gitee.dqcer.mcdull.framework.spi.I18nMessageProvider;
import io.gitee.dqcer.mcdull.framework.web.enums.EnumVO;
import io.gitee.dqcer.mcdull.framework.web.i18n.CustomizeLocaleResolver;
import io.gitee.dqcer.mcdull.framework.web.transform.SpringContextHolder;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.web.servlet.LocaleResolver;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.TimeZone;

/**
 * i18n配置
 *
 * @author dqcer
 * @since 2023/12/27
 */
@Configuration
public class I18nConfig implements SmartInitializingSingleton {

    protected Logger log = LoggerFactory.getLogger(getClass());

    @PostConstruct
    void setDefaultTimeZone() {
        final String timeZone = "UTC";
        TimeZone.setDefault(TimeZone.getTimeZone(timeZone));
        LogHelp.info(log, "setDefaultTimeZone: {}", timeZone);
    }

    @Bean
    public LocaleResolver localeResolver() {
        CustomizeLocaleResolver localeResolver = new CustomizeLocaleResolver();
        localeResolver.setDefaultLocale(Locale.US);
        return localeResolver;
    }


    @Bean
    public MessageSource messageSource() {
        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        messageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
//        boolean exists = ResourceUtil.getResource("i18n/message") != null;
//        if (exists) {
            messageSource.setBasenames("classpath:i18n/framework", "classpath:i18n/message");
//        } else {
//            messageSource.setBasenames("classpath:i18n/framework");
//        }

        messageSource.setCacheSeconds(-1);
        // TODO: 2023/12/27 修改路径可读取外部文件
        return messageSource;
    }


    @Override
    public void afterSingletonsInstantiated() {
        LogHelp.info(log, "i18nConfig i18n file loading...");
        EnumVO.setTextResolver(text -> {
            DynamicLocaleMessageSource messageSource = SpringContextHolder.getBean(DynamicLocaleMessageSource.class);
            return messageSource.getMessage(text);
        });
        this.reloadI18nFile();
    }

    private void reloadI18nFile() {
        try {
            I18nMessageProvider provider = SpringContextHolder.getBean(I18nMessageProvider.class);
            provider.refresh();
            LogHelp.info(log, "i18n database messages loaded");
        } catch (Exception e) {
            LogHelp.info(log, "i18n database messages not available, use properties fallback");
        }
    }
}
