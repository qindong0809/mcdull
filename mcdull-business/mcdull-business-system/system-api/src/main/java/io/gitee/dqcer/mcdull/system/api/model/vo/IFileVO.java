package io.gitee.dqcer.mcdull.system.api.model.vo;

import java.util.List;

public interface IFileVO {

    Integer getId();

    void setFileList(List<FileSimpleVO> fileList);
}
