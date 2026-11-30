package io.gitee.dqcer.mcdull.system.provider.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 口令体系配置。
 *
 * <p>两个字段都不再提供"可用的安全默认值"：
 * <ul>
 *   <li>{@code aes-key} 必须由部署环境注入（与前端硬编码密钥一致，32 字节）；
 *       本地开发在 {@code application-local.yml} 中给出兜底值，其余环境缺失即启动失败；</li>
 *   <li>{@code legacyEnabled} 默认关闭：存量 SHA1 口令只有在迁移窗口内显式开启后才能登录。</li>
 * </ul>
 *
 * @author dqcer
 */
@Data
@Component
@ConfigurationProperties(prefix = "mcdull.security.password")
public class PasswordProperties {

    /** 前端密码密文的 AES 密钥，必须 32 字节；为空或使用内置默认值（非本地环境）时启动失败 */
    private String aesKey;

    /** 是否兼容存量 SHA1 口令；默认关闭，仅在迁移窗口内显式开启 */
    private boolean legacyEnabled = false;
}
