package io.gitee.dqcer.mcdull.framework.base.storage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 会话契约白名单守护。
 *
 * <p>会话是 framework 与业务的边界。任何人往契约接口新增方法（尤其是业务字段），
 * 本测试立即失败——这是"防止多人协作时契约污染"的构建门禁。
 * 新增正当字段必须先在此显式登记白名单，等于强制一次架构评审。
 */
class UserSessionContractTest {

    private static final Set<String> ALLOWED = Stream.of(
            "getUserId", "setUserId", "getLoginName", "setLoginName",
            "getTenantId", "setTenantId", "getTenantIds", "setTenantIds",
            "getAdministratorFlag", "setAdministratorFlag", "getRoleId", "setRoleId",
            "getLanguage", "setLanguage", "getZoneIdStr", "setZoneIdStr",
            "getDateFormat", "setDateFormat", "getAppendTimezoneStyle", "setAppendTimezoneStyle",
            "getTraceId", "setTraceId", "getNow", "setNow",
            "getRequestUrl", "setRequestUrl", "getPermissionCode", "setPermissionCode",
            "getTimeZone", "getLocale", "copyCommon")
            .collect(Collectors.toUnmodifiableSet());

    @Test
    @DisplayName("只读契约只包含白名单方法")
    void readOnlyContractOnlyDeclaresWhitelistedMethods() {
        assertContractWhitelisted(IUserSession.class);
    }

    @Test
    @DisplayName("可写契约只包含白名单方法")
    void mutableContractOnlyDeclaresWhitelistedMethods() {
        assertContractWhitelisted(IMutableUserSession.class);
    }

    @Test
    @DisplayName("只读契约不得包含 setter")
    void readOnlyContractHasNoSetter() {
        Set<String> setters = declaredMethodNames(IUserSession.class).stream()
                .filter(name -> name.startsWith("set"))
                .collect(Collectors.toSet());
        assertTrue(setters.isEmpty(), "IUserSession 是只读契约，禁止出现 setter: " + setters);
    }

    @Test
    @DisplayName("可写契约继承只读契约")
    void mutableContractExtendsReadOnlyContract() {
        assertTrue(IUserSession.class.isAssignableFrom(IMutableUserSession.class),
                "IMutableUserSession 必须继承 IUserSession，保证写入方也能读");
    }

    @Test
    @DisplayName("两个实现都完整实现只读契约")
    void implementationsSatisfyReadOnlyContract() {
        assertTrue(IUserSession.class.isAssignableFrom(UnifySession.class));
        assertTrue(IUserSession.class.isAssignableFrom(CacheUserSession.class));
        assertTrue(IMutableUserSession.class.isAssignableFrom(UnifySession.class));
    }

    private static void assertContractWhitelisted(Class<?> contract) {
        Set<String> declared = declaredMethodNames(contract);
        Set<String> unexpected = declared.stream()
                .filter(name -> !ALLOWED.contains(name))
                .collect(Collectors.toSet());
        assertEquals(Set.of(), unexpected,
                contract.getSimpleName() + " 出现白名单外方法，请先在测试中登记并说明业务理由: " + unexpected);
    }

    private static Set<String> declaredMethodNames(Class<?> type) {
        return Stream.of(type.getDeclaredMethods())
                .filter(m -> !m.isSynthetic())  // 排除 JaCoCo 插桩等生成的合成方法
                .map(Method::getName)
                .collect(Collectors.toSet());
    }
}
