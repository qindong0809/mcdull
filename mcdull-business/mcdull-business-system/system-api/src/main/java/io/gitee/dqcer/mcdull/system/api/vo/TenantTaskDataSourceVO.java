package io.gitee.dqcer.mcdull.system.api.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 后台任务批量数据源传输对象。
 *
 * <p>与用户路由接口分离：任务按 tenantId 列表取数据源，不含授权语义，
 * 由 {@code /inner/**} Same-Token 保护调用来源。</p>
 *
 * @author dqcer
 */
@Data
public class TenantTaskDataSourceVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer tenantId;

    private String key;

    private String url;

    private String username;

    /** AES+Base64 密文；传输与缓存中始终是密文，由调用方使用前解密 */
    private String password;

    /** 隔离模式 code：1=独立库(DATABASE)，2=共享库-行隔离(ROW)；null 兼容旧数据，消费方兜底为 1 */
    private Integer isolationMode;
}
