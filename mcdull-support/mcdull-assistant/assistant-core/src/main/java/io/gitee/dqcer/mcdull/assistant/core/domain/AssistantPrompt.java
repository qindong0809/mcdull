package io.gitee.dqcer.mcdull.assistant.core.domain;

/**
 * 工单处理建议 Prompt 模板与输出解析（纯领域，无框架依赖）。
 *
 * <p>输出约定为两段固定标记，便于稳定解析；模型不可用时由应用层降级为固定文案，
 * 不臆造工单状态、不承诺执行任何写操作。</p>
 */
public final class AssistantPrompt {

    public static final String SYSTEM = """
            你是企业工单系统的辅助处理建议助手。约束：
            1. 仅基于给定的工单只读上下文给出中文摘要与处理建议，不得虚构数据；
            2. 不得要求或声称执行状态流转、分派、关闭等写操作，所有动作需人工确认；
            3. 严格按【摘要】与【建议】两段输出，不输出其他段落或 Markdown 标题。
            """;

    public static final String SUMMARY_MARK = "【摘要】";

    public static final String SUGGESTION_MARK = "【建议】";

    public static final String FALLBACK_SUMMARY = "AI 建议暂不可用，请依据工单信息人工判断。";

    public static final String FALLBACK_SUGGESTION = "建议人工受理并核对服务目录与 SLA 响应时限。";

    private AssistantPrompt() {
    }

    public static String userPrompt(String title, String description, String status,
                                    Integer priority, String serviceName) {
        return "服务：" + safe(serviceName) + "\n"
                + "标题：" + safe(title) + "\n"
                + "状态：" + safe(status) + "\n"
                + "优先级：P" + (priority == null ? "?" : priority) + "\n"
                + "描述：" + safe(description) + "\n"
                + "请输出【摘要】和【建议】两段。";
    }

    public static String extractSection(String raw, String startMark, String endMark) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        int start = raw.indexOf(startMark);
        if (start < 0) {
            return "";
        }
        int contentStart = start + startMark.length();
        int end = endMark == null ? raw.length() : raw.indexOf(endMark, contentStart);
        if (end < 0) {
            end = raw.length();
        }
        return raw.substring(contentStart, end).trim();
    }

    private static String safe(String text) {
        return text == null || text.isBlank() ? "（未提供）" : text.trim();
    }
}
