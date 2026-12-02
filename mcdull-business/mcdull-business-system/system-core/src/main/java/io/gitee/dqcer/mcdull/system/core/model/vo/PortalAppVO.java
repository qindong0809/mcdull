package io.gitee.dqcer.mcdull.system.core.model.vo;

import lombok.Data;

@Data
public class PortalAppVO {
    private String id;
    private String name;
    /**
     * 切换应用上下文使用的编码；快捷入口取归属应用编码
     */
    private String code;
    private String applicationCode;
    private String scope;
    private String group;
    private String badge;
    private String target;
    private Boolean favorite;
}
