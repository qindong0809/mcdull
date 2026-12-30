package io.gitee.dqcer.mcdull.system.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 数据源配置
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("platform_datasource")
public class DatasourceEntity extends BaseEntity<Integer> {

    private String datasourceName;

    private String jdbcUrl;

    private String username;

    private String passwordCipher;

    /** 是否共享库：true 供 ROW 行隔离租户共用，false 用于独立库 */
    @TableField("is_shared")
    private Boolean shared;

    private String remark;
}
