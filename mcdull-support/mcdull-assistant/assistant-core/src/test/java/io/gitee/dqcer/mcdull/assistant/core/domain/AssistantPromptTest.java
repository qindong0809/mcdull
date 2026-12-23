package io.gitee.dqcer.mcdull.assistant.core.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prompt 模板与输出解析测试（纯领域，无模型依赖）。
 */
class AssistantPromptTest {

    @Test
    void userPromptContainsContextAndHandlesMissingFields() {
        String prompt = AssistantPrompt.userPrompt("网络故障", null, "IN_PROGRESS", 2, "IT 支持");
        assertTrue(prompt.contains("服务：IT 支持"));
        assertTrue(prompt.contains("标题：网络故障"));
        assertTrue(prompt.contains("优先级：P2"));
        assertTrue(prompt.contains("描述：（未提供）"));
    }

    @Test
    void extractSectionsByMarkers() {
        String raw = "【摘要】员工报修网络\n【建议】先核查交换机端口与网线";
        assertEquals("员工报修网络",
                AssistantPrompt.extractSection(raw, AssistantPrompt.SUMMARY_MARK, AssistantPrompt.SUGGESTION_MARK));
        assertEquals("先核查交换机端口与网线",
                AssistantPrompt.extractSection(raw, AssistantPrompt.SUGGESTION_MARK, null));
    }

    @Test
    void extractSectionReturnsEmptyOnUnparsableOutput() {
        assertEquals("", AssistantPrompt.extractSection("无标记输出", AssistantPrompt.SUMMARY_MARK, AssistantPrompt.SUGGESTION_MARK));
        assertEquals("", AssistantPrompt.extractSection(null, AssistantPrompt.SUMMARY_MARK, null));
    }
}
