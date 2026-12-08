package io.gitee.dqcer.mcdull.framework.base.storage;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import io.gitee.dqcer.mcdull.framework.base.util.RandomUtil;

import java.util.Date;
import java.util.Locale;

/**
 * 用户上下文。
 *
 * <p>双入口设计：{@link #current()} 返回只读契约，普通业务与 framework starter 使用；
 * {@link #writable()} 返回可写契约，仅登录流程、审计切面与异步传播器使用。
 *
 * @author dqcer
 * @since 2021/08/19
 */
public final class UserContextHolder {

    static InheritableThreadLocal<IMutableUserSession> SESSION = new InheritableThreadLocal<>();

    private UserContextHolder() {
    }

    /** 只读视图：framework starter 与普通业务一律用这个 */
    public static IUserSession current() {
        return SESSION.get();
    }

    /** 可写视图：仅登录流程、审计切面与异步传播器使用 */
    public static IMutableUserSession writable() {
        return SESSION.get();
    }

    public static void setSession(IMutableUserSession session) {
        SESSION.set(session);
    }

    public static void clearSession() {
        SESSION.remove();
    }

    public static void setDefaultSession() {
        IMutableUserSession session = new UnifySession();
        session.setTraceId(RandomUtil.uuid());
        session.setNow(new Date());
        session.setDateFormat(DatePattern.NORM_DATETIME_PATTERN);
        session.setLanguage(Locale.SIMPLIFIED_CHINESE.getLanguage());
        session.setZoneIdStr("Asia/Shanghai");
        session.setAppendTimezoneStyle(false);
        session.setTenantId(0);
        session.setLoginName("system");
        session.setUserId("0");
        UserContextHolder.setSession(session);
    }

    public static boolean isAdmin() {
        IUserSession session = current();
        return session != null && Boolean.TRUE.equals(session.getAdministratorFlag());
    }

    public static Object currentUserId() {
        IUserSession session = current();
        return session != null ? session.getUserId() : null;
    }

    @SuppressWarnings("unchecked")
    public static <T> T currentUserId(Class<T> tClass) {
        if (tClass == Long.class) {
            return (T) userIdLong();
        }
        if (tClass == Integer.class) {
            return (T) userId();
        }
        return (T) userIdStr();
    }

    public static Long userIdLong() {
        IUserSession session = current();
        return session != null ? Convert.toLong(session.getUserId()) : null;
    }

    public static Integer userId() {
        IUserSession session = current();
        return session != null ? Convert.toInt(session.getUserId()) : null;
    }

    public static String userIdStr() {
        IUserSession session = current();
        return session != null ? Convert.toStr(session.getUserId()) : null;
    }

    public static String print() {
        IMutableUserSession session = SESSION.get();
        if (ObjUtil.isNotNull(session)) {
            return StrUtil.format("url: {}. userId: {}", session.getRequestUrl(), session.getUserId());
        }
        return StrUtil.EMPTY;
    }
}
