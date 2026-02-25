package com.company.kb.vector.qdrant;

import com.company.kb.ai.spi.VectorSearchResult;
import com.company.kb.ai.spi.VectorStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Qdrant 向量数据库适配实现
 * <p>
 * Qdrant 是一个高性能的向量数据库，支持：
 * - 多种距离度量（Cosine, Euclidean, Dot Product）
 * - 丰富的过滤条件
 * - 分布式部署
 * - 实时更新
 * <p>
 * 使用 Qdrant REST API，无需额外 SDK 依赖。
 *
 * @see <a href="https://qdrant.tech/documentation/">Qdrant Documentation</a>
 */
@Slf4j
public class QdrantVectorStore implements VectorStore {

    private final String baseUrl;
    private final String collectionName;
    private final String apiKey;
    private final int dimension;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public QdrantVectorStore(String host, int port, String collectionName, int dimension) {
        this(host, port, collectionName, dimension, null, 30);
    }

    public QdrantVectorStore(String host, int port, String collectionName, int dimension,
                              String apiKey, int timeoutSeconds) {
        this.baseUrl = "http://" + host + ":" + port;
        this.collectionName = collectionName;
        this.dimension = dimension;
        this.apiKey = apiKey;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(timeoutSeconds))
                .build();
    }

    @Override
    public void init() {
        log.info("初始化 Qdrant 连接: {}, collection={}", baseUrl, collectionName);
        if (!collectionExists()) {
            createCollection();
        }
    }

    @Override
    public void upsert(String id, float[] vector, Map<String, Object> metadata) {
        upsertBatch(List.of(id), List.of(vector), List.of(metadata));
    }

    @Override
    public void upsertBatch(List<String> ids, List<float[]> vectors, List<Map<String, Object>> metadataList) {
        try {
            List<Map<String, Object>> points = new ArrayList<>();
            for (int i = 0; i < ids.size(); i++) {
                Map<String, Object> point = new HashMap<>();
                point.put("id", hashId(ids.get(i)));
                point.put("vector", toFloatList(vectors.get(i)));

                Map<String, Object> payload = new HashMap<>(metadataList.get(i));
                payload.put("_original_id", ids.get(i));
                point.put("payload", payload);

                points.add(point);
            }

            Map<String, Object> body = Map.of("points", points);
            String json = objectMapper.writeValueAsString(body);

            HttpRequest request = buildRequest("/collections/" + collectionName + "/points", "PUT", json);
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.error("Qdrant upsert 失败: {}", response.body());
                throw new RuntimeException("Qdrant upsert error: " + response.statusCode());
            }
        } catch (Exception e) {
            throw new RuntimeException("Qdrant upsert 异常", e);
        }
    }

    @Override
    public List<VectorSearchResult> search(float[] queryVector, int topK, double scoreThreshold,
                                            Map<String, Object> metadataFilter) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("vector", toFloatList(queryVector));
            body.put("limit", topK);
            body.put("with_payload", true);
            body.put("score_threshold", scoreThreshold);

            if (metadataFilter != null && !metadataFilter.isEmpty()) {
                body.put("filter", buildFilter(metadataFilter));
            }

            String json = objectMapper.writeValueAsString(body);
            HttpRequest request = buildRequest("/collections/" + collectionName + "/points/search", "POST", json);
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.error("Qdrant search 失败: {}", response.body());
                throw new RuntimeException("Qdrant search error: " + response.statusCode());
            }

            return parseSearchResults(response.body());
        } catch (Exception e) {
            throw new RuntimeException("Qdrant search 异常", e);
        }
    }

    @Override
    public List<VectorSearchResult> hybridSearch(float[] queryVector, List<String> keywords,
                                                  int topK, double vectorWeight, double keywordWeight,
                                                  Map<String, Object> metadataFilter) {
        Map<String, Object> filter = new HashMap<>();
        if (metadataFilter != null) {
            filter.putAll(metadataFilter);
        }
        if (keywords != null && !keywords.isEmpty()) {
            filter.put("_keywords", keywords);
        }
        return search(queryVector, topK, 0.0, filter);
    }

    @Override
    public VectorSearchResult getById(String id) {
        try {
            Map<String, Object> body = Map.of(
                    "ids", List.of(hashId(id)),
                    "with_payload", true,
                    "with_vector", true
            );

            String json = objectMapper.writeValueAsString(body);
            HttpRequest request = buildRequest("/collections/" + collectionName + "/points", "POST", json);
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                return null;
            }

            var tree = objectMapper.readTree(response.body());
            var result = tree.path("result");
            if (result.isArray() && result.size() > 0) {
                return parsePoint(result.get(0));
            }
            return null;
        } catch (Exception e) {
            log.warn("Qdrant getById 异常: {}", e.getMessage());
            return null;
        }
    }

    @Override
    public void deleteByIds(List<String> ids) {
        try {
            List<Long> hashedIds = ids.stream().map(this::hashId).collect(Collectors.toList());
            Map<String, Object> body = Map.of("points", hashedIds);
            String json = objectMapper.writeValueAsString(body);

            HttpRequest request = buildRequest("/collections/" + collectionName + "/points/delete", "POST", json);
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.error("Qdrant delete 失败: {}", response.body());
            }
        } catch (Exception e) {
            throw new RuntimeException("Qdrant delete 异常", e);
        }
    }

    @Override
    public void deleteByDocumentId(Long documentId) {
        try {
            Map<String, Object> filter = Map.of(
                    "must", List.of(Map.of(
                            "key", "document_id",
                            "match", Map.of("value", documentId)
                    ))
            );
            Map<String, Object> body = Map.of("filter", filter);
            String json = objectMapper.writeValueAsString(body);

            HttpRequest request = buildRequest("/collections/" + collectionName + "/points/delete", "POST", json);
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.error("Qdrant deleteByDocumentId 失败: {}", response.body());
            }
        } catch (Exception e) {
            throw new RuntimeException("Qdrant deleteByDocumentId 异常", e);
        }
    }

    @Override
    public void createIndex(IndexConfig config) {
        try {
            String metricType = switch (config.metricType().toUpperCase()) {
                case "L2", "EUCLIDEAN" -> "Euclid";
                case "IP", "DOT" -> "Dot";
                default -> "Cosine";
            };

            Map<String, Object> body = Map.of(
                    "vectors", Map.of(
                            "size", config.dimension(),
                            "distance", metricType
                    )
            );
            String json = objectMapper.writeValueAsString(body);

            HttpRequest request = buildRequest("/collections/" + config.name(), "PUT", json);
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.error("Qdrant createIndex 失败: {}", response.body());
            }
        } catch (Exception e) {
            throw new RuntimeException("Qdrant createIndex 异常", e);
        }
    }

    @Override
    public void dropIndex(String indexName) {
        try {
            HttpRequest request = buildRequest("/collections/" + indexName, "DELETE", null);
            httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            log.warn("Qdrant dropIndex 异常: {}", e.getMessage());
        }
    }

    @Override
    public boolean indexExists(String indexName) {
        try {
            HttpRequest request = buildRequest("/collections/" + indexName, "GET", null);
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public boolean isHealthy() {
        try {
            HttpRequest request = buildRequest("/", "GET", null);
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public long count() {
        try {
            HttpRequest request = buildRequest("/collections/" + collectionName, "GET", null);
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                var tree = objectMapper.readTree(response.body());
                return tree.path("result").path("points_count").asLong(-1);
            }
            return -1;
        } catch (Exception e) {
            return -1;
        }
    }

    @Override
    public int dimension() {
        return dimension;
    }

    @Override
    public String getType() {
        return "qdrant";
    }

    @Override
    public IndexInfo getIndexInfo() {
        return new IndexInfo(collectionName, count(), dimension, "COSINE");
    }

    // ==================== 私有方法 ====================

    private boolean collectionExists() {
        return indexExists(collectionName);
    }

    private void createCollection() {
        createIndex(IndexConfig.cosine(collectionName, dimension));
        log.info("创建 Qdrant collection: {}", collectionName);
    }

    private HttpRequest buildRequest(String path, String method, String body) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .header("Content-Type", "application/json");

        if (apiKey != null && !apiKey.isEmpty()) {
            builder.header("api-key", apiKey);
        }

        return switch (method) {
            case "POST" -> builder.POST(HttpRequest.BodyPublishers.ofString(body != null ? body : "")).build();
            case "PUT" -> builder.PUT(HttpRequest.BodyPublishers.ofString(body != null ? body : "")).build();
            case "DELETE" -> builder.DELETE().build();
            default -> builder.GET().build();
        };
    }

    private Map<String, Object> buildFilter(Map<String, Object> metadataFilter) {
        List<Map<String, Object>> must = new ArrayList<>();

        if (metadataFilter.containsKey("max_permission_level")) {
            int maxLevel = (int) metadataFilter.get("max_permission_level");
            must.add(Map.of(
                    "key", "permission_level",
                    "range", Map.of("lte", maxLevel)
            ));
        }

        if (metadataFilter.containsKey("category_ids")) {
            @SuppressWarnings("unchecked")
            List<Long> categoryIds = (List<Long>) metadataFilter.get("category_ids");
            must.add(Map.of(
                    "key", "category_id",
                    "match", Map.of("any", categoryIds)
            ));
        }

        if (metadataFilter.containsKey("document_id")) {
            must.add(Map.of(
                    "key", "document_id",
                    "match", Map.of("value", metadataFilter.get("document_id"))
            ));
        }

        return must.isEmpty() ? Map.of() : Map.of("must", must);
    }

    private List<VectorSearchResult> parseSearchResults(String json) {
        List<VectorSearchResult> results = new ArrayList<>();
        try {
            var tree = objectMapper.readTree(json);
            var resultArray = tree.path("result");

            for (var item : resultArray) {
                results.add(parseSearchItem(item));
            }
        } catch (Exception e) {
            log.error("解析 Qdrant 搜索结果失败", e);
        }
        return results;
    }

    private VectorSearchResult parseSearchItem(com.fasterxml.jackson.databind.JsonNode item) {
        var payload = item.path("payload");
        Map<String, Object> metadata = new HashMap<>();

        payload.fields().forEachRemaining(entry -> {
            var value = entry.getValue();
            if (value.isNumber()) {
                metadata.put(entry.getKey(), value.numberValue());
            } else if (value.isBoolean()) {
                metadata.put(entry.getKey(), value.booleanValue());
            } else {
                metadata.put(entry.getKey(), value.asText());
            }
        });

        String originalId = (String) metadata.getOrDefault("_original_id", String.valueOf(item.path("id").asLong()));
        String content = (String) metadata.getOrDefault("content", "");

        return VectorSearchResult.builder()
                .id(originalId)
                .score(item.path("score").asDouble())
                .metadata(metadata)
                .content(content)
                .build();
    }

    private VectorSearchResult parsePoint(com.fasterxml.jackson.databind.JsonNode point) {
        var payload = point.path("payload");
        Map<String, Object> metadata = new HashMap<>();

        payload.fields().forEachRemaining(entry -> {
            var value = entry.getValue();
            if (value.isNumber()) {
                metadata.put(entry.getKey(), value.numberValue());
            } else {
                metadata.put(entry.getKey(), value.asText());
            }
        });

        String originalId = (String) metadata.getOrDefault("_original_id", String.valueOf(point.path("id").asLong()));

        return VectorSearchResult.builder()
                .id(originalId)
                .score(1.0)
                .metadata(metadata)
                .content((String) metadata.getOrDefault("content", ""))
                .build();
    }

    private List<Float> toFloatList(float[] array) {
        List<Float> list = new ArrayList<>(array.length);
        for (float f : array) {
            list.add(f);
        }
        return list;
    }

    private long hashId(String id) {
        return Math.abs(id.hashCode());
    }
}
