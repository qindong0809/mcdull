package io.gitee.dqcer.mcdull.assistant.core.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 装配单栈 Spring AI ChatClient（仅在模型 Bean 就绪时启用）。
 */
@Configuration
@ConditionalOnBean(ChatModel.class)
public class AssistantChatClientConfig {

    @Bean
    public ChatClient assistantChatClient(ChatModel chatModel) {
        return ChatClient.builder(chatModel).build();
    }
}
