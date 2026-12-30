package io.gitee.dqcer.mcdull.system.api.vo;

import lombok.Data;

/**
 * 租户数据源远程 VO。
 *
 * @author dqcer
 */
@Data
public class RemoteTenantDataSourceInfoVO {

    private String key;

    private Integer tenantId;

    private String url;

    private String username;

    /** AES+Base64 密文；缓存与 Feign 传输中始终是密文，由 resolver 使用前解密 */
    private String password;

    /** 隔离模式 code：1=独立库(DATABASE)，2=共享库-行隔离(ROW) */
    private Integer isolationMode;
}
