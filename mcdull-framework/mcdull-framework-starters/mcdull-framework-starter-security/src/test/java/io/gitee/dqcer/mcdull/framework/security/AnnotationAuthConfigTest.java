package io.gitee.dqcer.mcdull.framework.security;

import cn.dev33.satoken.strategy.SaStrategy;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 校验超级管理员权限码 ALL_CODE="*:*:*" 能匹配任意层级的权限码，
 * 修复 sa-token 默认 vagueMatch 匹配不到 ticket:read 等两段码的问题。
 */
class AnnotationAuthConfigTest {

    @Test
    void allCodeMatchesPermissionsOfAnySegmentCount() {
        new AnnotationAuthConfig().rewriteSaStrategy();
        List<String> allCode = List.of(GlobalConstant.ALL_CODE);
        assertTrue(SaStrategy.instance.hasElement.apply(allCode, "ticket:read"));
        assertTrue(SaStrategy.instance.hasElement.apply(allCode, "ticket:create"));
        assertTrue(SaStrategy.instance.hasElement.apply(allCode, "ticket:admin:type"));
        assertTrue(SaStrategy.instance.hasElement.apply(allCode, "system:user:export"));
        assertTrue(SaStrategy.instance.hasElement.apply(List.of("*"), "ticket:read"));
    }

    @Test
    void normalPermissionMatchingKeepsDefaultBehavior() {
        new AnnotationAuthConfig().rewriteSaStrategy();
        assertTrue(SaStrategy.instance.hasElement.apply(List.of("ticket:read"), "ticket:read"));
        assertTrue(SaStrategy.instance.hasElement.apply(List.of("ticket:*"), "ticket:read"));
        assertFalse(SaStrategy.instance.hasElement.apply(List.of("ticket:read"), "ticket:create"));
        assertFalse(SaStrategy.instance.hasElement.apply(List.of(), "ticket:read"));
    }
}
