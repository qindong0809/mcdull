package io.gitee.dqcer.mcdull.system.api.vo;

import lombok.Data;

/**
 * 平台级数据源远程描述符。
 *
 * <p>供统一调度库等基础设施使用；密码在 Feign 传输中始终是密文。</p>
 *
 * @author dqcer
 */
@Data
public class RemotePlatformDataSourceInfoVO {

    private String code;

    private String scope;

    private String url;

    private String username;

    /** AES+Base64 密文；由调用方使用前解密，禁止明文传输 */
    private String password;

    private String driverClassName;
}
