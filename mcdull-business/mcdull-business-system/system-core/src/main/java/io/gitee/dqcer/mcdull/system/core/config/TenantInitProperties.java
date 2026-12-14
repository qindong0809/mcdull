package io.gitee.dqcer.mcdull.system.core.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "mcdull.tenant")
public class TenantInitProperties {
    /** 租户初始化脚本目录，约定 {initScriptDir}/{应用code}/*.full.sql */
    private String initScriptDir = "release/v2.0.0/tenant";
    /** 运行中任务超过该时长仍未结束，视为僵尸任务并在下次初始化时回收（秒） */
    private long taskTtlSeconds = 180L;
}
