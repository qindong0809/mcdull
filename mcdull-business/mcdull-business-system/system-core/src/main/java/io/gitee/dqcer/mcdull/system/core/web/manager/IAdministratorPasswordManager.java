package io.gitee.dqcer.mcdull.system.core.web.manager;

/**
 * 管理端口令加解密契约，独立于业务端 {@code IPasswordManager}。
 */
public interface IAdministratorPasswordManager {

    String decrypt(String webPassword);

    String encode(String rawPassword);

    String encodeFromWeb(String webPassword);

    boolean matches(String webPassword, String stored);
}
