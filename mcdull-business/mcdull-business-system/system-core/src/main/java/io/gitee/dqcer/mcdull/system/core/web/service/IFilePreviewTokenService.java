package io.gitee.dqcer.mcdull.system.core.web.service;

import io.gitee.dqcer.mcdull.system.core.model.dto.PreviewTokenCreateDTO;
import io.gitee.dqcer.mcdull.system.core.model.vo.PreviewTokenVO;

/**
 * 预览令牌服务。
 */
public interface IFilePreviewTokenService {

    /**
     * 申请短时预览令牌。
     */
    PreviewTokenVO create(PreviewTokenCreateDTO dto);

    /**
     * 校验令牌，失败时抛出业务异常。
     */
    PreviewContext verify(String token);

    /**
     * 令牌校验通过后的上下文。
     */
    class PreviewContext {
        private final String fileKey;
        private final String purpose;

        public PreviewContext(String fileKey, String purpose) {
            this.fileKey = fileKey;
            this.purpose = purpose;
        }

        public String getFileKey() {
            return fileKey;
        }

        public String getPurpose() {
            return purpose;
        }
    }
}
