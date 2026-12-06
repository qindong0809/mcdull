package io.gitee.dqcer.mcdull.system.core.util.administrator;

import java.util.Locale;

public final class I18nLanguageUtil {

    private I18nLanguageUtil() {
    }

    public static String toDbCode(Locale locale) {
        if (locale == null) {
            return null;
        }
        String language = locale.getLanguage().toLowerCase(Locale.ROOT);
        String country = locale.getCountry().toUpperCase(Locale.ROOT);
        if (country.isEmpty()) {
            return language;
        }
        return language + "_" + country;
    }

    public static String toDbCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        String normalized = code.trim().replace('-', '_');
        int index = normalized.indexOf('_');
        if (index < 0) {
            return normalized.toLowerCase(Locale.ROOT);
        }
        String language = normalized.substring(0, index).toLowerCase(Locale.ROOT);
        String country = normalized.substring(index + 1).toUpperCase(Locale.ROOT);
        return language + "_" + country;
    }
}
