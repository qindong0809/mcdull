package io.gitee.dqcer.mcdull.framework.tag.context;

import com.alibaba.ttl.TransmittableThreadLocal;
import io.gitee.dqcer.mcdull.framework.tag.EnvTagContext;

public class EnvTagContextHolder {

    public static final String HEADER_ENV_TAG = EnvTagContext.HEADER_ENV_TAG;
    public static final String META_ENV_TAG = EnvTagContext.META_ENV_TAG;
    public static final String DEFAULT_TAG = EnvTagContext.DEFAULT_TAG;

    private static final TransmittableThreadLocal<String> CONTEXT = new TransmittableThreadLocal<>();

    public static void setTag(String tag) {
        CONTEXT.set(tag);
    }

    public static String getTag() {
        return CONTEXT.get();
    }

    public static void clear() {
        CONTEXT.remove();
    }
}
