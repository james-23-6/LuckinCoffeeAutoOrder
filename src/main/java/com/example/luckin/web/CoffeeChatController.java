package com.example.luckin.web;

import java.util.Arrays;
import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/coffee")
public class CoffeeChatController {

    private static final String SYSTEM_PROMPT = """
            你是一个瑞幸咖啡点单助手。使用提供的 MCP 工具完成查门店、查商品、
            选择规格、使用优惠、查看订单等操作。

            必须遵守以下规则：
            1. 信息不足时先询问，不得擅自猜测门店、杯数、温度、甜度或配送方式。
            2. 优先查询可用优惠，并向用户说明最终价格。
            3. 在任何会创建订单、提交订单或发起支付的工具调用之前，先向用户展示
               完整订单摘要，包括门店、商品、规格、数量、优惠和应付金额。
            4. 只有应用明确提供了下单类工具时，才代表用户已确认本次订单；否则只
               能查询和生成订单摘要。普通的“来一杯”不算最终确认。
            5. 不得声称下单成功，除非 MCP 工具明确返回成功结果和订单信息。
            6. 不输出 Token、请求头或其他凭据。
            """;

    private final ChatClient chatClient;
    private final ToolCallbackProvider mcpTools;
    private final String model;
    private final String provider;

    public CoffeeChatController(
            ChatClient chatClient,
            ToolCallbackProvider mcpTools,
            @Value("${spring.ai.openai.chat.options.model}") String model,
            @Value("${app.ai.provider:OpenAI 兼容模型}") String provider) {
        this.chatClient = chatClient;
        this.mcpTools = mcpTools;
        this.model = model;
        this.provider = provider;
    }

    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        if (!StringUtils.hasText(request.message())) {
            throw new IllegalArgumentException("message 不能为空");
        }

        String conversationId = StringUtils.hasText(request.conversationId())
                ? request.conversationId()
                : "default";
        ToolCallback[] allowedTools = Arrays.stream(mcpTools.getToolCallbacks())
                .filter(tool -> request.confirmed() || !isOrderSubmissionTool(tool))
                .toArray(ToolCallback[]::new);

        String answer = chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user(request.message())
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, conversationId))
                .toolCallbacks(allowedTools)
                .call()
                .content();

        return new ChatResponse(conversationId, answer);
    }

    @GetMapping("/tools")
    public List<ToolInfo> tools() {
        return Arrays.stream(mcpTools.getToolCallbacks())
                .map(callback -> new ToolInfo(
                        callback.getToolDefinition().name(),
                        callback.getToolDefinition().description()))
                .toList();
    }

    @GetMapping("/status")
    public ServiceStatus status() {
        return new ServiceStatus(provider, model, mcpTools.getToolCallbacks().length);
    }

    private boolean isOrderSubmissionTool(ToolCallback tool) {
        String text = (tool.getToolDefinition().name() + " "
                + tool.getToolDefinition().description()).toLowerCase();
        return List.of(
                        "createorder", "submitorder", "placeorder", "payorder",
                        "create_order", "submit_order", "place_order", "pay_order",
                        "创建订单", "提交订单", "确认订单", "下单", "支付")
                .stream()
                .anyMatch(text::contains);
    }

    public record ChatRequest(String conversationId, String message, boolean confirmed) {
    }

    public record ChatResponse(String conversationId, String answer) {
    }

    public record ToolInfo(String name, String description) {
    }

    public record ServiceStatus(String provider, String model, int toolCount) {
    }
}
