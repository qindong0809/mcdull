package io.gitee.dqcer.mcdull.assistant.api.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

/**
 * AI 处理建议视图（仅为建议，不触发工单状态流转）。
 */
@Data
public class AssistantAdviceVO implements VO {

    private String summary;

    private String suggestion;

    private String model;

    /** 模型不可用时的降级标记，前端据此提示「AI 暂不可用」 */
    private boolean fallback;
}
