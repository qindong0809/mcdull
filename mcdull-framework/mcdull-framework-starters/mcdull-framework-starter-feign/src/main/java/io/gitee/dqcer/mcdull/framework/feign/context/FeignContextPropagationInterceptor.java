package io.gitee.dqcer.mcdull.framework.feign.context;

import cn.hutool.core.util.StrUtil;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import io.gitee.dqcer.mcdull.framework.base.constants.HttpHeaderConstants;
import io.gitee.dqcer.mcdull.framework.base.storage.UnifySession;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Feign 调用上下文透传拦截器。
 *
 * <p>优先从 {@link UserContextHolder} 获取会话（兼容异步线程池、定时任务等无 Web Request 场景），
 * 兜底从当前 Web 请求头透传，适用于未经过登录拦截器的内部透传场景。
 *
 * @author dqcer
 * @since 2026/11/30
 */
public class FeignContextPropagationInterceptor implements RequestInterceptor {

    private static final Logger log = LoggerFactory.getLogger(FeignContextPropagationInterceptor.class);

    @Override
    public void apply(RequestTemplate requestTemplate) {
        if (log.isDebugEnabled()) {
            log.debug("Feign RequestInterceptor Path: {}", requestTemplate.path());
        }

        // 1. 优先从 UserContextHolder 获取会话（兼容异步线程池、定时任务等无 Web Request 场景）
        UnifySession session = UserContextHolder.getSession();
        if (session != null) {
            setHeaderIfNotBlank(requestTemplate, HttpHeaderConstants.U_ID, session.getUserId());
            if (session.getTenantId() != null) {
                setHeaderIfNotBlank(requestTemplate, HttpHeaderConstants.T_ID, String.valueOf(session.getTenantId()));
            }
            setHeaderIfNotBlank(requestTemplate, HttpHeaderConstants.TRACE_ID_HEADER, session.getTraceId());
            return;
        }

        // 2. 兜底从当前 Web 请求头透传（适用于未经过登录拦截器的内部透传场景）
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            setHeaderIfNotBlank(requestTemplate, HttpHeaderConstants.U_ID, request.getHeader(HttpHeaderConstants.U_ID));
            setHeaderIfNotBlank(requestTemplate, HttpHeaderConstants.T_ID, request.getHeader(HttpHeaderConstants.T_ID));
            setHeaderIfNotBlank(requestTemplate, HttpHeaderConstants.TRACE_ID_HEADER, request.getHeader(HttpHeaderConstants.TRACE_ID_HEADER));
            return;
        }

        if (log.isDebugEnabled()) {
            log.debug("Feign 调用无上下文会话信息, path: {}", requestTemplate.path());
        }
    }

    private void setHeaderIfNotBlank(RequestTemplate template, String name, String value) {
        if (StrUtil.isNotBlank(value)) {
            template.header(name, value);
        }
    }
}
