package com.company.kb.ai.provider.ollama;

import com.company.kb.ai.spi.LlmService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

/**
 * Ollama Chat 实现
 * <p>
 * 调用本地 Ollama 服务的 /api/chat 接口。
 * 适用于私有化部署场景，无需外部 API Key。
 */
@Slf4j
public class OllamaLlmService implements LlmService {

    private final String baseUrl;
    private final String model;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OllamaLlmService(String baseUrl, String model, int timeoutSeconds) {
        this.baseUrl = baseUrl;
        this.model = model;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(timeoutSeconds))
                .build();
    }

    @Override
    public String chat(String systemPrompt, String userMessage) {
        return callApi(systemPrompt, userMessage);
    }

    @Override
    public String chatWithContext(String systemPrompt, List<String> context, String question) {
        StringBuilder userMsg = new StringBuilder();
        userMsg.append("参考以下文档片段回答问题：\n\n");
        for (int i = 0; i < context.size(); i++) {
            userMsg.append("[片段").append(i + 1).append("] ").append(context.get(i)).append("\n\n");
        }
        userMsg.append("问题：").append(question);
        return callApi(systemPrompt, userMsg.toString());
    }

    private String callApi(String systemPrompt, String userMessage) {
        try {
            String body = """
                    {
                      "model": "%s",
                      "messages": [
                        {"role": "system", "content": "%s"},
                        {"role": "user", "content": "%s"}
                      ],
                      "stream": false
                    }
                    """.formatted(model, escapeJson(systemPrompt), escapeJson(userMessage));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/chat"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new RuntimeException("Ollama Chat API error: " + response.statusCode());
            }

            var tree = objectMapper.readTree(response.body());
            return tree.get("message").get("content").asText();
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Ollama Chat 调用异常", e);
        }
    }

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
