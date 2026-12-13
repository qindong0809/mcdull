package io.gitee.dqcer.mcdull.system.core.web.service;

import io.gitee.dqcer.mcdull.system.core.model.dto.UnzipInspectDTO;
import io.gitee.dqcer.mcdull.system.core.model.vo.UnzipInspectVO;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 压缩包临时服务：预检、条目流式预览/下载、临时打包导出。
 * 所有操作均不写对象存储、不写 sys_file。
 */
public interface IFileArchiveService {

    UnzipInspectVO inspect(UnzipInspectDTO dto);

    void writeEntry(IFileArchiveTokenService.ArchiveContext context, HttpServletResponse response);

    void writeExport(IFileArchiveTokenService.ArchiveContext context, HttpServletResponse response);
}
