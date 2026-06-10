package com.example.luckin.config;

import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Configuration
public class AiConfiguration {

    @Bean
    McpSyncHttpClientRequestCustomizer luckinAuthorizationCustomizer(
            @Value("${luckin.mcp.token}") String token) {
        if (!StringUtils.hasText(token)) {
            throw new IllegalStateException("请设置环境变量 LUCKIN_MCP_TOKEN");
        }
        return (request, method, endpoint, body, context) ->
                request.header("Authorization", "Bearer " + token);
    }

    @Bean
    ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .maxMessages(30)
                .build();
    }

    @Bean
    ChatClient chatClient(ChatClient.Builder builder, ChatMemory chatMemory) {
        return builder
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }
}
