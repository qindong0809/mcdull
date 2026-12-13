package io.gitee.dqcer.mcdull.system.core.web.service;

import io.gitee.dqcer.mcdull.system.core.model.dto.UnzipEntryTokenDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.UnzipExportDTO;
import io.gitee.dqcer.mcdull.system.core.model.vo.ArchiveTokenVO;

import java.util.List;

/**
 * 压缩包临时访问令牌服务。
 */
public interface IFileArchiveTokenService {

    ArchiveTokenVO createEntryToken(UnzipEntryTokenDTO dto);

    ArchiveTokenVO createExportToken(UnzipExportDTO dto);

    ArchiveContext verify(String token);

    class ArchiveContext {
        private final String fileKey;
        private final String entryPath;
        private final List<String> entryPaths;
        private final String purpose;

        public ArchiveContext(String fileKey, String entryPath, List<String> entryPaths, String purpose) {
            this.fileKey = fileKey;
            this.entryPath = entryPath;
            this.entryPaths = entryPaths;
            this.purpose = purpose;
        }

        public String getFileKey() {
            return fileKey;
        }

        public String getEntryPath() {
            return entryPath;
        }

        public List<String> getEntryPaths() {
            return entryPaths;
        }

        public String getPurpose() {
            return purpose;
        }
    }
}
