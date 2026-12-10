package io.gitee.dqcer.mcdull.framework.feign.credential;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.spi.security.InternalCredentialProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

/**
 * 为内部调用附加内部凭证（当前实现为 Sa-Token Same-Token）。
 *
 * <p>两个必须遵守的约束：
 * <ol>
 *   <li><b>作用域</b>：只对内部契约路径（{@code /inner}）注入。Feign 的
 *       {@code RequestInterceptor} 是全局生效的，不加限定就会把内部凭证发给任何目标，
 *       包括未来的第三方 {@code @FeignClient(url=...)} —— 那是一条凭证外泄路径。</li>
 *   <li><b>覆盖而非追加</b>：{@code RequestTemplate.header()} 是追加语义，而上游传入的同名头
 *       会先出现在列表里，接收方 {@code getHeader()} 取第一个值。必须先删除再写入，
 *       否则伪造头依然生效。</li>
 * </ol>
 *
 * <p>凭证类型本身由 {@link InternalCredentialProvider} 抽象，本类不认识 Sa-Token。
 *
 * @author dqcer
 */
public class InternalCredentialInterceptor implements RequestInterceptor {

    private static final Logger log = LoggerFactory.getLogger(InternalCredentialInterceptor.class);

    /** 内部契约路径前缀（精确到段，避免 {@code /innerxxx} 误判） */
    private static final String INNER_PREFIX = GlobalConstant.INNER_API + "/";

    private final Supplier<InternalCredentialProvider> providerSupplier;

    public InternalCredentialInterceptor(Supplier<InternalCredentialProvider> providerSupplier) {
        this.providerSupplier = providerSupplier;
    }

    @Override
    public void apply(RequestTemplate template) {
        if (!isInternalCall(template.path())) {
            return;
        }
        InternalCredentialProvider provider = providerSupplier.get();
        if (provider == null || !provider.enabled()) {
            return;
        }
        String credential = provider.credential();
        if (credential == null || credential.isEmpty()) {
            // 取不到凭证时不发送空头：接收方会按未授权拒绝，问题在日志与 401 上暴露，而不是静默放行
            log.debug("内部调用缺少可用凭证，跳过注入。path={}", template.path());
            return;
        }
        String headerName = provider.headerName();
        template.removeHeader(headerName);
        template.header(headerName, credential);
    }

    /**
     * 是否内部契约调用。
     *
     * <p>注意 {@code RequestTemplate.path()} 的真实行为：未设置 target 时返回纯路径
     * （{@code /inner/...}），设置 target 后返回完整 URL
     * （{@code 服务名/inner/...}，例如 {@code system-bootstrap/inner/...}）。拦截器执行时 target 通常已设置，
     * 因此必须先把 scheme + authority 剥掉再判断前缀，否则线上所有内部调用都会漏注入。
     *
     * @param rawPath {@code template.path()} 的原始值
     * @return true 表示需要附加凭证
     */
    private boolean isInternalCall(String rawPath) {
        String path = toPath(rawPath);
        if (path == null) {
            return false;
        }
        return path.equals(GlobalConstant.INNER_API) || path.startsWith(INNER_PREFIX);
    }

    /**
     * 从原始 path 中提取路径部分（兼容"纯路径"与"完整 URL"两种形态）。
     *
     * @param raw 原始值，可能为 null
     * @return 以 / 开头的路径；无法判定时返回 null
     */
    static String toPath(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        int schemeEnd = raw.indexOf("://");
        if (schemeEnd < 0) {
            return raw.startsWith("/") ? raw : "/" + raw;
        }
        int pathStart = raw.indexOf('/', schemeEnd + 3);
        return pathStart < 0 ? "/" : raw.substring(pathStart);
    }
}
