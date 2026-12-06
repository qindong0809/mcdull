package io.gitee.dqcer.mcdull.system.core.model.vo.administrator;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

import java.util.List;

@Data
public class I18nImportPreviewVO implements VO {

    private String batchNo;

    private Integer addCount;

    private Integer updateCount;

    private Integer sameCount;

    private Integer invalidCount;

    private Integer conflictCount;

    private List<I18nImportItemVO> items;
}
