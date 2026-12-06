package io.gitee.dqcer.mcdull.system.core.model.dto.administrator;

import io.gitee.dqcer.mcdull.framework.base.dto.PagedDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class I18nMessageQueryDTO extends PagedDTO {

    @Schema(description = "搜索词")
    private String searchWord;

    @Schema(description = "翻译文案模糊搜索")
    private String translationText;

    @Schema(description = "范围: frontend/backend/framework")
    private String scope;

    @Schema(description = "应用编码")
    private String applicationCode;

    @Schema(description = "语言代码")
    private String languageCode;

    @Schema(description = "是否发布")
    private Boolean publish;
}
