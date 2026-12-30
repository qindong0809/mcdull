package io.gitee.dqcer.mcdull.framework.base.storage;

import cn.hutool.core.util.StrUtil;
import io.gitee.dqcer.mcdull.framework.base.exception.TenantRoutingException;
import io.gitee.dqcer.mcdull.framework.base.wrapper.TenantCode;

/**
 * 租户上下文：切库与行级注入的唯一事实源。
 *
 * <p>公共层统一管理当前租户身份与隔离模式，业务层不感知。
 * 快照不可变，跨线程传播时直接传引用即为防御性拷贝，无需额外复制。
 *
 * <p>所有读取入口 fail-closed：上下文缺失或租户标识为空时拒绝执行，
 * 禁止回退到 0 / 空串，避免共享库下的跨租户读写。
 *
 * @author dqcer
 */
public final class TenantContext {

    private static final InheritableThreadLocal<Snapshot> HOLDER = new InheritableThreadLocal<>();

    private TenantContext() {
    }

    /**
     * 不可变租户快照；{@code tenantId} 采用字符串以对齐 {@code tenant_id varchar(40)}。
     */
    public record Snapshot(String tenantId, TenantIsolationMode mode) {
    }

    /**
     * 绑定当前租户上下文。调用方必须在请求/任务结束时配对 {@link #clear()}。
     */
    public static void bind(String tenantId, TenantIsolationMode mode) {
        if (StrUtil.isBlank(tenantId) || mode == null) {
            throw new TenantRoutingException(TenantCode.ROUTING_VIOLATION);
        }
        HOLDER.set(new Snapshot(tenantId, mode));
    }

    public static void clear() {
        HOLDER.remove();
    }

    /**
     * 返回当前快照，未绑定时为 {@code null}；供异步传播器捕获使用。
     */
    public static Snapshot current() {
        return HOLDER.get();
    }

    /**
     * fail-closed 读取当前租户 ID。
     */
    public static String currentTenantId() {
        Snapshot snapshot = HOLDER.get();
        if (snapshot == null || StrUtil.isBlank(snapshot.tenantId())) {
            throw new TenantRoutingException(TenantCode.ROUTING_VIOLATION);
        }
        return snapshot.tenantId();
    }

    /**
     * fail-closed 读取当前隔离模式。
     */
    public static TenantIsolationMode currentMode() {
        Snapshot snapshot = HOLDER.get();
        if (snapshot == null || snapshot.mode() == null) {
            throw new TenantRoutingException(TenantCode.ROUTING_VIOLATION);
        }
        return snapshot.mode();
    }

    /**
     * 在指定租户作用域内执行，退出后恢复原上下文（支持嵌套）。
     * 用于无登录态的后台任务与内部回调入口。
     */
    public static void withTenant(String tenantId, TenantIsolationMode mode, Runnable action) {
        Snapshot previous = HOLDER.get();
        Snapshot next;
        if (StrUtil.isBlank(tenantId) || mode == null) {
            throw new TenantRoutingException(TenantCode.ROUTING_VIOLATION);
        }
        next = new Snapshot(tenantId, mode);
        HOLDER.set(next);
        try {
            action.run();
        } finally {
            if (previous == null) {
                HOLDER.remove();
            } else {
                HOLDER.set(previous);
            }
        }
    }
}
