package io.gitee.dqcer.mcdull.system.core.web.manager.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.symmetric.AES;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.security.PasswordUtil;
import io.gitee.dqcer.mcdull.system.core.config.AdministratorPasswordProperties;
import io.gitee.dqcer.mcdull.system.core.web.manager.IAdministratorPasswordManager;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 管理端口令 Manager：使用独立 AES 密钥解密前端密文，存储仍为 BCrypt。
 */
@Slf4j
@Service
public class AdministratorPasswordManagerImpl implements IAdministratorPasswordManager {

    @Resource
    private AdministratorPasswordProperties properties;

    @PostConstruct
    public void init() {
        String key = properties.getAesKey();
        if (StrUtil.isBlank(key) || key.getBytes(StandardCharsets.UTF_8).length != 32) {
            throw new IllegalStateException(
                    "mcdull.security.administrator-password.aes-key must be 32 bytes; "
                            + "set MCDULL_ADMINISTRATOR_PASSWORD_AES_KEY");
        }
    }

    @Override
    public String decrypt(String webPassword) {
        if (StrUtil.isBlank(webPassword)) {
            return StrUtil.EMPTY;
        }
        try {
            byte[] decoded = Base64.getDecoder().decode(webPassword);
            AES aes = new AES(properties.getAesKey().getBytes(StandardCharsets.UTF_8));
            return new String(aes.decrypt(decoded), StandardCharsets.UTF_8);
        } catch (Exception e) {
            LogHelp.error(log, "管理端口令解密失败", e);
            return StrUtil.EMPTY;
        }
    }

    @Override
    public String encode(String rawPassword) {
        return PasswordUtil.encode(rawPassword);
    }

    @Override
    public String encodeFromWeb(String webPassword) {
        String raw = this.decrypt(webPassword);
        if (StrUtil.isEmpty(raw)) {
            throw new BusinessException("管理端口令解密失败");
        }
        return this.encode(raw);
    }

    @Override
    public boolean matches(String webPassword, String stored) {
        if (StrUtil.isBlank(stored)) {
            return false;
        }
        String raw = this.decrypt(webPassword);
        if (StrUtil.isEmpty(raw)) {
            return false;
        }
        return PasswordUtil.matches(raw, stored);
    }
}
