package io.gitee.dqcer.mcdull.system.core.web.service;

import io.gitee.dqcer.mcdull.system.core.model.dto.FileTaskCreateDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.UnzipInspectDTO;
import io.gitee.dqcer.mcdull.system.core.model.vo.FileTaskVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.UnzipInspectVO;

/**
 * 压缩包服务：预检与服务端解压任务。
 */
public interface IFileArchiveService {

    /**
     * ZIP 目录预检，不落库、不上传。
     */
    UnzipInspectVO inspect(UnzipInspectDTO dto);

    /**
     * 创建并异步执行服务端解压任务。
     */
    FileTaskVO createUnzipTask(FileTaskCreateDTO dto);
}
