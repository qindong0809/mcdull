package io.gitee.dqcer.mcdull.framework.security.advice;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import cn.dev33.satoken.exception.SaTokenException;
import io.gitee.dqcer.mcdull.framework.base.wrapper.CodeEnum;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

/**
 * 校验 Sa-Token 异常到统一返回码的映射：登录态失效 401，权限不足 403。
 */
class SaTokenExceptionAdviceTest {

    private final SaTokenExceptionAdvice advice = new SaTokenExceptionAdvice(mock(ObjectProvider.class));

    @Test
    void notPermissionMapsToForbidden() {
        Result<?> result = advice.toResult(new NotPermissionException("ticket:read", "default").setCode(11051));
        assertEquals(CodeEnum.POWER_CHECK_MODULE.getCode(), result.getCode());
        assertEquals(CodeEnum.POWER_CHECK_MODULE.getMessage(), result.getMessage());
    }

    @Test
    void notRoleMapsToForbidden() {
        Result<?> result = advice.toResult(new NotRoleException("admin", "default").setCode(11041));
        assertEquals(CodeEnum.POWER_CHECK_MODULE.getCode(), result.getCode());
    }

    @Test
    void tokenTimeoutMapsToUnauthorized() {
        SaTokenException exception = new NotLoginException("token timeout", "default", NotLoginException.TOKEN_TIMEOUT);
        exception.setCode(11016);
        Result<?> result = advice.toResult(exception);
        assertEquals(CodeEnum.TIMEOUT_LOGIN.getCode(), result.getCode());
        assertEquals(401, result.getCode());
        assertEquals(CodeEnum.TIMEOUT_LOGIN.getMessage(), result.getMessage());
    }

    @Test
    void notLoginMapsToUnauthorized() {
        SaTokenException exception = new NotLoginException("not login", "default", NotLoginException.NOT_TOKEN);
        exception.setCode(11010);
        Result<?> result = advice.toResult(exception);
        assertEquals(CodeEnum.UN_AUTHORIZATION.getCode(), result.getCode());
        assertEquals(CodeEnum.UN_AUTHORIZATION.getMessage(), result.getMessage());
    }
}
