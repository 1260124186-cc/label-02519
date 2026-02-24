package com.company.kb.ai.provider.openai;

import com.company.kb.ai.spi.LlmService;
import com.company.kb.ai.spi.RetryHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;

/**
 * OpenAI Chat 实现
 * <p>
 * 支持 OpenAI / Azure OpenAI / 任何兼容 OpenAI Chat API 的服务。
 * 内置重试机制（指数退避）、流式响应、Token 估算。
 */
@Slf4j
public class OpenAiLlmService implements LlmService {

    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final int maxTokens;
    private final double temperature;
    private final int maxRetries;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OpenAiLlmService(String baseUrl, String apiKey, String model,
                             int timeoutSeconds, int maxTokens, double temperature) {
        this(baseUrl, apiKey, model, timeoutSeconds, maxTokens, temperature, 3);
    }

    public OpenAiLlmService(String baseUrl, String apiKey, String model,
                             int timeoutSeconds, int maxTokens, double temperature, int maxRetries) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.model = model;
        this.maxTokens = maxTokens;
        this.temperature = temperature;
        this.maxRetries = maxRetries;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(timeoutSeconds))
                .build();
    }

    @Override
    public String chat(String systemPrompt, String userMessage) {
        return RetryHelper.withRetry(
                () -> callChatApi(systemPrompt, userMessage, false),
                maxRetries, 1000);
    }

    @Override
    public String chatWithContext(String systemPrompt, List<String> context, String question) {
        String userMsg = buildContextMessage(context, question);

        // Token 窗口管理：估算总 token 数，超限时截断上下文
        int totalTokens = estimateTokens(systemPrompt) + estimateTokens(userMsg) + maxTokens;
        if (totalTokens > 120_000) {
            log.warn("预估 Token 数 {} 接近上限，截断上下文", totalTokens);
            userMsg = userMsg.substring(0, Math.min(userMsg.length(), 80_000));
        }

        String finalUserMsg = userMsg;
        return RetryHelper.withRetry(
                () -> callChatApi(systemPrompt, finalUserMsg, false),
                maxRetries, 1000);
    }

    @Override
    public void chatWithContextStream(String systemPrompt, List<String> context,
                                       String question, Consumer<String> onToken) {
        String userMsg = buildContextMessage(context, question);
        String responseBody = RetryHelper.withRetry(
                () -> callChatApi(systemPrompt, userMsg, true),
                maxRetries, 1000);

        // 解析 SSE 流式响应
        for (String line : responseBody.split("\n")) {
            if (line.startsWith("data: ") && !line.contains("[DONE]")) {
                try {
                    String json = line.substring(6);
                    var tree = objectMapper.readTree(json);
                    var delta = tree.path("choices").path(0).path("delta").path("content");
                    if (!delta.isMissingNode()) {
                        onToken.accept(delta.asText());
                    }
                } catch (Exception e) {
                    log.debug("解析流式 token 失败: {}", line);
                }
            }
        }
    }

    private String callChatApi(String systemPrompt, String userMessage, boolean stream) {
        try {
            String body = """
                    {
                      "model": "%s",
                      "messages": [
                        {"role": "system", "content": "%s"},
                        {"role": "user", "content": "%s"}
                      ],
                      "max_tokens": %d,
                      "temperature": %s,
                      "stream": %s
                    }
                    """.formatted(model, escapeJson(systemPrompt), escapeJson(userMessage),
                    maxTokens, temperature, stream);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 429) {
                throw new RuntimeException("OpenAI 限流 (429)，触发重试");
            }
            if (response.statusCode() != 200) {
                throw new RuntimeException("OpenAI Chat API error: " + response.statusCode());
            }

            if (stream) {
                return response.body(); // 返回原始 SSE 文本，由调用方解析
            }

            var tree = objectMapper.readTree(response.body());
            // 记录 token 使用量
            var usage = tree.path("usage");
            if (!usage.isMissingNode()) {
                log.info("Token 使用: prompt={}, completion={}, total={}",
                        usage.path("prompt_tokens").asInt(),
                        usage.path("completion_tokens").asInt(),
                        usage.path("total_tokens").asInt());
            }
            return tree.get("choices").get(0).get("message").get("content").asText();
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("OpenAI Chat 调用异常", e);
        }
    }

    private String buildContextMessage(List<String> context, String question) {
        StringBuilder sb = new StringBuilder("参考以下文档片段回答问题：\n\n");
        for (int i = 0; i < context.size(); i++) {
            sb.append("[片段").append(i + 1).append("] ").append(context.get(i)).append("\n\n");
        }
        sb.append("问题：").append(question);
        return sb.toString();
    }

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
