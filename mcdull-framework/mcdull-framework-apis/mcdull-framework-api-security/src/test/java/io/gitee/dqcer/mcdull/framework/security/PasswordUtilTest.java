package io.gitee.dqcer.mcdull.framework.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    @Test
    void encodedPasswordMatchesRawAndIsNotPlaintext() {
        String raw = "a-strong-test-password";
        String encoded = PasswordUtil.encode(raw);

        assertNotEquals(raw, encoded, "BCrypt 结果不得是明文");
        assertTrue(PasswordUtil.matches(raw, encoded), "正确口令必须匹配");
    }

    @Test
    void wrongPasswordDoesNotMatch() {
        String encoded = PasswordUtil.encode("correct-password");
        assertTrue(!PasswordUtil.matches("wrong-password", encoded), "错误口令不得匹配");
    }
}
