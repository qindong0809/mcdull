package io.gitee.dqcer.mcdull.framework.base.storage;

import java.io.Serializable;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

/**
 * 只读会话契约。
 *
 * <p>framework starter 与普通业务 service 一律只拿到本类型——只有 getter，没有 setter。
 * 拿到手的调用方没有能力修改会话，也就没有动机往契约里加业务字段。
 *
 * <p>契约只包含"框架承载、各方只读"的上下文：身份、展示偏好、链路技术与当前角色 ID。
 * <b>禁止加入业务字段</b>：ArchUnit 白名单规则 {@code userSessionContractWhitelistRule} 会拦截任何新增方法。
 *
 * @author dqcer
 * @since 2024/09/29
 */
public interface IUserSession extends Serializable {

    // ========== 身份核心 ==========

    String getUserId();

    String getLoginName();

    Integer getTenantId();

    /** 用户被授权的租户 ID 集合 */
    Set<Integer> getTenantIds();

    Boolean getAdministratorFlag();

    /** 当前生效角色 ID（多角色时按确定性规则选取） */
    Integer getRoleId();

    // ========== 展示偏好（framework 序列化使用） ==========

    String getLanguage();

    String getZoneIdStr();

    String getDateFormat();

    Boolean getAppendTimezoneStyle();

    // ========== 默认方法 ==========

    default TimeZone getTimeZone() {
        return TimeZone.getTimeZone(this.getZoneIdStr());
    }

    default Locale getLocale() {
        return Locale.forLanguageTag(this.getLanguage());
    }
}
