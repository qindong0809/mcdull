package io.gitee.dqcer.mcdull.system.api.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 可用租户摘要：供跨服务后台任务枚举租户库使用。
 *
 * <p>只暴露路由与任务过滤所需的最小字段，不泄露数据源连接信息。
 * applicationCode 是租户声明开通的应用列表，由调用方按自身应用编码过滤。</p>
 *
 * @author dqcer
 */
@Data
public class EnabledTenantVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer tenantId;

    private String databaseName;

    private List<String> applicationCode;
}
