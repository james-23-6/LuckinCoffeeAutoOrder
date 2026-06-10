# Spring AI + 瑞幸 MCP 点单助手

这是一个 Spring Boot Web 示例。Spring AI 将瑞幸远程 MCP 工具注册为大模型工具，
用户可以用自然语言查门店、选商品、使用优惠和点单。

## 环境要求

- JDK 17+
- Maven 3.9+
- 支持 Tool Calling 的 OpenAI 兼容模型
- 瑞幸 AI 开放平台 MCP Token

## 推荐：使用国内模型

项目继续使用 Spring AI 的 OpenAI 兼容客户端，不需要改写业务或 MCP 调用代码。
只需配置供应商的兼容地址、API Key 和模型名。

### 阿里云百炼（推荐）

百炼可在一个平台使用通义千问等模型，国内网络访问更稳定。请选择支持工具调用的模型。

```powershell
$env:LUCKIN_MCP_TOKEN="你的瑞幸Token"
$env:AI_PROVIDER="阿里云百炼"
$env:AI_API_KEY="你的百炼API Key"
$env:AI_BASE_URL="https://dashscope.aliyuncs.com/compatible-mode"
$env:AI_MODEL="qwen-plus"
mvn spring-boot:run
```

### DeepSeek 直连

```powershell
$env:LUCKIN_MCP_TOKEN="你的瑞幸Token"
$env:AI_PROVIDER="DeepSeek"
$env:AI_API_KEY="你的DeepSeek API Key"
$env:AI_BASE_URL="https://api.deepseek.com"
$env:AI_MODEL="deepseek-v4-flash"
mvn spring-boot:run
```

`deepseek-v4-flash` 支持 Tool Calling。旧别名 `deepseek-chat` 计划于
2026 年 7 月 24 日弃用，因此示例直接使用当前模型名。

> 模型必须支持 Tool Calling。供应商可能调整模型能力和名称，接入时请以其官方控制台为准。

### OpenAI

```powershell
$env:LUCKIN_MCP_TOKEN="你的瑞幸Token"
$env:AI_PROVIDER="OpenAI"
$env:AI_API_KEY="你的OpenAI API Key"
$env:AI_BASE_URL="https://api.openai.com"
$env:AI_MODEL="gpt-4.1-mini"
mvn spring-boot:run
```

打开 `http://localhost:8080`。

## 接口

```text
POST /api/coffee/chat
GET  /api/coffee/tools
GET  /api/coffee/status
```

模型先返回订单摘要后，用户核对无误，再发送 `confirmed: true`。未确认时，Java
代码不会向模型暴露创建、提交和支付类 MCP 工具，这层限制独立于提示词。

## 安全说明

- API Key 与 MCP Token 仅从环境变量读取，不要写入配置文件或提交到 Git。
- Java 工具调用层会拦截创建、提交和支付类工具，明确确认后才会放行。
- 上线前请访问 `/api/coffee/tools` 核对瑞幸实际返回的工具名称，并完善
  `isOrderSubmissionTool` 的匹配规则。
- MCP Token 对应个人瑞幸账号和登录态，请按密码级别保管。
