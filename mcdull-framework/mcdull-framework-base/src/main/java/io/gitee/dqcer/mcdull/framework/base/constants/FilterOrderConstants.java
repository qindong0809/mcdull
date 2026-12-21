package io.gitee.dqcer.mcdull.framework.base.constants;

/**
 * 过滤器顺序契约。
 * <p>
 * 集中定义 Servlet Filter 与 Gateway GlobalFilter 的 order，避免跨 starter 依靠魔数和注释协调。
 * 数值与 {@code Ordered.HIGHEST_PRECEDENCE} 对齐，但本类不依赖 spring-core，
 * 使 framework-base 保持零 Spring 依赖。
 *
 * @author dqcer
 */
public final class FilterOrderConstants {

    /** 最高优先级，等价于 Ordered.HIGHEST_PRECEDENCE */
    public static final int HIGHEST = Integer.MIN_VALUE;

    /** 跨域：必须先于鉴权，保证 401 响应携带 CORS 头 */
    public static final int CORS = HIGHEST;

    /** 染色标签提取：必须在请求上下文装配前完成 */
    public static final int ENV_TAG = HIGHEST + 10;

    /** 网关链路日志：traceId 注入与 MDC 初始化 */
    public static final int GATEWAY_TRACE_LOG = HIGHEST;

    /** 网关内部凭证注入：显式排在链路日志之后，覆盖客户端伪造头 */
    public static final int GATEWAY_FORWARD_AUTH = HIGHEST + 1;

    /** 请求上下文装配：traceId / MDC / UnifySession */
    public static final int REQUEST_CONTEXT = 2;

    /** 会话鉴权：必须晚于 REQUEST_CONTEXT，向其建好的 UnifySession 回填登录态 */
    public static final int AUTH_SESSION = 3;

    private FilterOrderConstants() {
    }
}
