package com.company.kb.ai.provider.ollama;

import com.company.kb.ai.spi.EmbeddingService;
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
 * Ollama Embedding 实现
 * <p>
 * 调用本地 Ollama 服务的 /api/embeddings 接口。
 * 适用于私有化部署场景，无需外部 API Key。
 */
@Slf4j
public class OllamaEmbeddingService implements EmbeddingService {

    private final String baseUrl;
    private final String model;
    private final int dim;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OllamaEmbeddingService(String baseUrl, String model, int timeoutSeconds, int dimension) {
        this.baseUrl = baseUrl;
        this.model = model;
        this.dim = dimension;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(timeoutSeconds))
                .build();
    }

    @Override
    public float[] embed(String text) {
        try {
            String body = "{\"model\":\"%s\",\"prompt\":\"%s\"}".formatted(model, escapeJson(text));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/embeddings"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new RuntimeException("Ollama Embedding API error: " + response.statusCode());
            }

            var tree = objectMapper.readTree(response.body());
            var embedding = tree.get("embedding");
            float[] vec = new float[embedding.size()];
            for (int i = 0; i < embedding.size(); i++) {
                vec[i] = (float) embedding.get(i).asDouble();
            }
            return vec;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Ollama Embedding 调用异常", e);
        }
    }

    @Override
    public List<float[]> embedBatch(List<String> texts) {
        List<float[]> results = new ArrayList<>();
        for (String text : texts) {
            results.add(embed(text));
        }
        return results;
    }

    @Override
    public int dimension() {
        return dim;
    }

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
