package io.gitee.dqcer.mcdull.framework.spi;

import java.util.Locale;

/**
 * 国际化文案数据源扩展点。
 * <p>框架层只依赖该 SPI，不依赖具体业务模块。</p>
 */
public interface I18nMessageProvider {

    /**
     * 从外部数据源读取文案，未命中返回 null。
     */
    String getMessage(String scope, Locale locale, String key);

    /**
     * 刷新外部数据源缓存。
     */
    void refresh();
}
