package io.gitee.dqcer.mcdull.framework.base.constants;

/**
 * HTTP 头参数集中定义。
 * <p>
 * 所有跨服务传递的头统一以 {@code _HEADER} 结尾命名，头值保持既有线协议不变。
 *
 * @author dqcer
 * @since 2022/07/26
 */
@SuppressWarnings("unused")
public class HttpHeaderConstants {

    /**
     * 禁止实例化
     */
    private HttpHeaderConstants() {
        throw new AssertionError();
    }

    /**
     * 授权头
     */
    public static final String AUTHORIZATION_HEADER = "Authorization";

    /**
     * Bearer 前缀
     */
    public static final String BEARER = "Bearer ";

    /**
     * 租户 id 头
     */
    public static final String TENANT_ID_HEADER = "tid";

    /**
     * 当前角色 id 头（多角色用户切换角色后由前端逐请求携带）
     */
    public static final String ROLE_ID_HEADER = "rid";

    /**
     * 用户 id 头
     */
    public static final String UID_HEADER = "uid";

    /**
     * 内部调用凭证头
     */
    public static final String TOKEN_HEADER = "token";

    /**
     * 链路追踪头
     */
    public static final String TRACE_ID_HEADER = "x-trace-header";

    /**
     * Feign 请求标识头。由 Feign 上下文拦截器在调用时生成，模板重试时复用，服务端可将其解释为幂等键。
     */
    public static final String FEIGN_REQUEST_ID_HEADER = "x-request-id";

    /**
     * traceId 合法格式：32 位十六进制，与 {@code RandomUtil.uuid()} 输出一致
     */
    public static final String TRACE_ID_PATTERN = "[0-9a-fA-F]{32}";

    /**
     * 日志跟踪 id
     * eg: MDC.put(LOG_TRACE_ID, "uuid");
     */
    public static final String LOG_TRACE_ID = "traceId";

    /**
     * 未知
     */
    public static final String UNKNOWN = "unknown";

    /**
     * @deprecated 使用 {@link #UID_HEADER}
     */
    @Deprecated
    public static final String U_ID = UID_HEADER;

    /**
     * @deprecated 使用 {@link #TENANT_ID_HEADER}
     */
    @Deprecated
    public static final String T_ID = TENANT_ID_HEADER;

    /**
     * @deprecated 使用 {@link #TOKEN_HEADER}
     */
    @Deprecated
    public static final String TOKEN = TOKEN_HEADER;

    /**
     * @deprecated 使用 {@link #AUTHORIZATION_HEADER}
     */
    @Deprecated
    public static final String AUTHORIZATION = AUTHORIZATION_HEADER;
}
