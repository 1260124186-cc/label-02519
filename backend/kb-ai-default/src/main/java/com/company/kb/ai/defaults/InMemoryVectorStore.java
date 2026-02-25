package com.company.kb.ai.defaults;

import com.company.kb.ai.spi.VectorSearchResult;
import com.company.kb.ai.spi.VectorStore;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

/**
 * 内存向量存储实现（仅用于开发测试）
 * <p>
 * 生产环境应替换为 Milvus / Qdrant / PGVector 等实现。
 */
@Slf4j
public class InMemoryVectorStore implements VectorStore {

    private final Map<String, float[]> vectors = new LinkedHashMap<>();
    private final Map<String, Map<String, Object>> metadata = new LinkedHashMap<>();

    @Override
    public void upsert(String id, float[] vector, Map<String, Object> meta) {
        vectors.put(id, vector);
        metadata.put(id, meta);
    }

    @Override
    public void upsertBatch(List<String> ids, List<float[]> vecs, List<Map<String, Object>> metas) {
        for (int i = 0; i < ids.size(); i++) {
            upsert(ids.get(i), vecs.get(i), metas.get(i));
        }
    }

    @Override
    public List<VectorSearchResult> search(float[] queryVector, int topK,
                                            double scoreThreshold, Map<String, Object> filter) {
        List<VectorSearchResult> results = new ArrayList<>();
        for (Map.Entry<String, float[]> entry : vectors.entrySet()) {
            Map<String, Object> meta = metadata.get(entry.getKey());

            // 权限前置过滤
            if (filter != null) {
                if (filter.containsKey("max_permission_level")) {
                    int maxLevel = (int) filter.get("max_permission_level");
                    int docLevel = (int) meta.getOrDefault("permission_level", 0);
                    if (docLevel > maxLevel) continue;
                }
                if (filter.containsKey("category_ids")) {
                    @SuppressWarnings("unchecked")
                    List<Long> allowedCats = (List<Long>) filter.get("category_ids");
                    Long catId = ((Number) meta.getOrDefault("category_id", 0L)).longValue();
                    if (!allowedCats.contains(catId)) continue;
                }
            }

            double score = cosineSimilarity(queryVector, entry.getValue());
            if (score >= scoreThreshold) {
                results.add(VectorSearchResult.builder()
                        .id(entry.getKey())
                        .score(score)
                        .metadata(meta)
                        .content((String) meta.get("content"))
                        .build());
            }
        }
        results.sort((a, b) -> Double.compare(b.getScore(), a.getScore()));
        return results.subList(0, Math.min(topK, results.size()));
    }

    @Override
    public void deleteByIds(List<String> ids) {
        ids.forEach(id -> {
            vectors.remove(id);
            metadata.remove(id);
        });
    }

    @Override
    public void deleteByDocumentId(Long documentId) {
        String prefix = documentId + "_";
        vectors.keySet().removeIf(k -> k.startsWith(prefix));
        metadata.keySet().removeIf(k -> k.startsWith(prefix));
    }

    private double cosineSimilarity(float[] a, float[] b) {
        double dot = 0, normA = 0, normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB) + 1e-10);
    }

    @Override
    public boolean isHealthy() {
        return true;
    }

    @Override
    public long count() {
        return vectors.size();
    }

    @Override
    public String getType() {
        return "memory";
    }

    @Override
    public VectorSearchResult getById(String id) {
        if (!vectors.containsKey(id)) {
            return null;
        }
        Map<String, Object> meta = metadata.get(id);
        return VectorSearchResult.builder()
                .id(id)
                .score(1.0)
                .metadata(meta)
                .content((String) meta.get("content"))
                .build();
    }

    @Override
    public int dimension() {
        if (vectors.isEmpty()) {
            return -1;
        }
        return vectors.values().iterator().next().length;
    }

    @Override
    public IndexInfo getIndexInfo() {
        return new IndexInfo("memory", count(), dimension(), "COSINE");
    }

    /**
     * 清空所有数据（测试用）
     */
    public void clear() {
        vectors.clear();
        metadata.clear();
    }
}
