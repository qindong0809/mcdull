package io.gitee.dqcer.mcdull.framework.feign;

import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.exception.FeignBizException;
import io.gitee.dqcer.mcdull.framework.base.exception.FeignServiceErrorException;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 内部服务调用的异常透传契约回归。
 *
 * <p>服务端把异常类型写进 {@link InnerResult} 元数据，客户端 {@code unwrap()} 反射还原原始异常。
 * 这里用纯对象验证该契约，不依赖 Feign HTTP 栈与外部服务，保证本地无 Docker 也能跑。
 */
class InnerResultExceptionPropagationTest {

    @Test
    @DisplayName("异常元数据随响应传输，客户端 unwrap 还原为服务端原始业务异常")
    void shouldRestoreOriginalExceptionTypeFromMetadata() {
        InnerResult<String> remote = InnerResult.error(
                50001,
                "User not found",
                new BusinessException("system.user.not_found"),
                "stack-summary");

        assertEquals(BusinessException.class.getName(), remote.getExceptionClass());
        assertEquals("stack-summary", remote.getExceptionDetail());

        BusinessException thrown = assertThrows(BusinessException.class, remote::unwrap);
        assertEquals("User not found", thrown.getMessage());
    }

    @Test
    @DisplayName("服务端异常带 (int,String) 构造器时，客户端用 code+message 还原")
    void shouldRestoreViaCodeAndMessageConstructor() {
        InnerResult<Void> remote = InnerResult.error(
                40001,
                "参数非法",
                new CodeMessageException(40001, "参数非法"),
                null);

        CodeMessageException thrown = assertThrows(CodeMessageException.class, remote::checkOk);
        assertEquals(40001, thrown.getCode());
        assertEquals("参数非法", thrown.getMessage());
    }

    @Test
    @DisplayName("本地无该异常类时安全降级为 FeignBizException，且不丢失原始响应")
    void shouldFallbackWhenExceptionClassIsUnknown() {
        InnerResult<Void> remote = InnerResult.<Void>builder()
                .withCode(500)
                .withMessage("boom")
                .withExceptionClass("com.example.NoSuchException")
                .build();

        FeignBizException thrown = assertThrows(FeignBizException.class, remote::checkOk);
        assertNotNull(thrown.getResult());
        assertEquals(500, thrown.getResult().getCode());
    }

    @Test
    @DisplayName("无异常元数据时降级为 FeignBizException")
    void shouldFallbackWhenNoExceptionMetadata() {
        InnerResult<Void> remote = InnerResult.error(500, "boom");

        assertThrows(FeignBizException.class, remote::checkOk);
    }

    @Test
    @DisplayName("成功但 data 为 null 时严格 unwrap 抛错，unwrapOrNull 放行")
    void shouldRejectNullDataOnlyInStrictUnwrap() {
        InnerResult<String> remote = InnerResult.success();

        assertTrue(remote.isOk());
        assertThrows(FeignServiceErrorException.class, remote::unwrap);
        assertNull(remote.unwrapOrNull());
    }

    /**
     * 用于验证 {@code (int, String)} 构造器还原策略；必须 public static 以便反射实例化。
     */
    public static class CodeMessageException extends RuntimeException {

        private final int code;

        public CodeMessageException(int code, String message) {
            super(message);
            this.code = code;
        }

        public int getCode() {
            return code;
        }
    }
}
