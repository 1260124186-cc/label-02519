package com.company.kb.ai.provider.openai;

import com.company.kb.ai.spi.EmbeddingService;
import com.company.kb.ai.spi.RetryHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * OpenAI Embedding 实现
 * <p>
 * 支持 OpenAI / Azure OpenAI / 任何兼容 OpenAI Embedding API 的服务。
 * 内置重试机制（指数退避）。
 */
@Slf4j
public class OpenAiEmbeddingService implements EmbeddingService {

    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final int dim;
    private final int maxRetries;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OpenAiEmbeddingService(String baseUrl, String apiKey, String model,
                                   int timeoutSeconds, int dimension) {
        this(baseUrl, apiKey, model, timeoutSeconds, dimension, 3);
    }

    public OpenAiEmbeddingService(String baseUrl, String apiKey, String model,
                                   int timeoutSeconds, int dimension, int maxRetries) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.model = model;
        this.dim = dimension;
        this.maxRetries = maxRetries;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(timeoutSeconds))
                .build();
    }

    @Override
    public float[] embed(String text) {
        return embedBatch(List.of(text)).get(0);
    }

    @Override
    public List<float[]> embedBatch(List<String> texts) {
        return RetryHelper.withRetry(() -> doEmbedBatch(texts), maxRetries, 1000);
    }

    @Override
    public int dimension() {
        return dim;
    }

    private List<float[]> doEmbedBatch(List<String> texts) {
        try {
            StringBuilder inputArray = new StringBuilder("[");
            for (int i = 0; i < texts.size(); i++) {
                if (i > 0) inputArray.append(",");
                inputArray.append("\"").append(escapeJson(texts.get(i))).append("\"");
            }
            inputArray.append("]");

            String body = "{\"model\":\"%s\",\"input\":%s}".formatted(model, inputArray);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/embeddings"))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 429) {
                throw new RuntimeException("OpenAI 限流 (429)，触发重试");
            }
            if (response.statusCode() != 200) {
                throw new RuntimeException("OpenAI Embedding API error: " + response.statusCode());
            }

            return parseEmbeddingResponse(response.body(), texts.size());
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("OpenAI Embedding 调用异常", e);
        }
    }

    private List<float[]> parseEmbeddingResponse(String json, int count) {
        List<float[]> result = new ArrayList<>();
        try {
            var tree = objectMapper.readTree(json);
            var data = tree.get("data");
            for (int i = 0; i < count; i++) {
                var embedding = data.get(i).get("embedding");
                float[] vec = new float[embedding.size()];
                for (int j = 0; j < embedding.size(); j++) {
                    vec[j] = (float) embedding.get(j).asDouble();
                }
                result.add(vec);
            }
            // 记录 token 使用量
            var usage = tree.path("usage");
            if (!usage.isMissingNode()) {
                log.debug("Embedding Token 使用: total={}", usage.path("total_tokens").asInt());
            }
        } catch (Exception e) {
            throw new RuntimeException("解析 Embedding 响应失败", e);
        }
        return result;
    }

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
