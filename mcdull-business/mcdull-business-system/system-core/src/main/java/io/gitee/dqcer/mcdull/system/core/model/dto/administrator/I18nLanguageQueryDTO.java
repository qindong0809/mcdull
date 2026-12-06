package io.gitee.dqcer.mcdull.system.core.model.dto.administrator;

import io.gitee.dqcer.mcdull.framework.base.dto.PagedDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class I18nLanguageQueryDTO extends PagedDTO {

    @Schema(description = "搜索词")
    private String searchWord;
}
