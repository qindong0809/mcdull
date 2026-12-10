package io.gitee.dqcer.mcdull.system.core.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 管理端口令传输密钥配置。
 *
 * <p>与 {@link PasswordProperties} 完全隔离，管理端不能复用业务端 AES 密钥。
 */
@Data
@Component
@ConfigurationProperties(prefix = "mcdull.security.administrator-password")
public class AdministratorPasswordProperties {

    /** 管理端前端口令密文的 AES 密钥，必须 32 字节 */
    private String aesKey;
}
