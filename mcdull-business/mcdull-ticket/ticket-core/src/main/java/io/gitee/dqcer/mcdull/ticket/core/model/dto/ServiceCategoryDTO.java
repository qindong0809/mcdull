package io.gitee.dqcer.mcdull.ticket.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 服务目录分类新增/编辑入参。
 */
@Data
public class ServiceCategoryDTO implements DTO {

    private Integer id;

    @NotBlank(message = "ticket.category.code.required")
    private String categoryCode;

    @NotBlank(message = "ticket.category.name.required")
    private String categoryName;

    private Integer parentId;

    private String icon;

    private Integer sort;
}
