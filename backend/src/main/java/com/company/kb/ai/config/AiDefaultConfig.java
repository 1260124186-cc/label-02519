package com.company.kb.ai.config;

import com.company.kb.ai.spi.DocumentChunker;
import com.company.kb.ai.spi.EmbeddingService;
import com.company.kb.ai.spi.LlmService;
import com.company.kb.ai.spi.VectorStore;
import com.company.kb.ai.spi.VectorSearchResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.*;

/**
 * AI 组件默认实现配置
 * <p>
 * 提供内存级别的默认实现，用于开发和测试。
 * 生产环境应通过配置切换为真实实现。
 */
@Slf4j
@Configuration
public class AiDefaultConfig {

    /**
     * 默认分块器：按固定长度分块
     */
    @Bean
    @ConditionalOnProperty(name = "kb.ai.embedding-provider", havingValue = "local", matchIfMissing = true)
    public DocumentChunker defaultDocumentChunker() {
        log.info("使用默认文档分块器（固定长度）");
        return (content, chunkSize, chunkOverlap) -> {
            List<DocumentChunker.DocumentChunk> chunks = new ArrayList<>();
            if (content == null || content.isEmpty()) return chunks;

            int start = 0;
            int index = 0;
            while (start < content.length()) {
                int end = Math.min(start + chunkSize, content.length());
                chunks.add(DocumentChunker.DocumentChunk.builder()
                        .index(index++)
                        .content(content.substring(start, end))
                        .startOffset(start)
                        .endOffset(end)
                        .build());
                start += chunkSize - chunkOverlap;
            }
            return chunks;
        };
    }

    /**
     * 默认 Embedding 服务：随机向量（仅用于开发测试）
     */
    @Bean
    @ConditionalOnProperty(name = "kb.ai.embedding-provider", havingValue = "local", matchIfMissing = true)
    public EmbeddingService defaultEmbeddingService() {
        log.warn("使用默认 Embedding 服务（随机向量），仅用于开发测试！");
        return new EmbeddingService() {
            private static final int DIM = 384;
            private final Random random = new Random(42);

            @Override
            public float[] embed(String text) {
                float[] vec = new float[DIM];
                // 基于文本 hashCode 生成伪向量，保证相同文本得到相同向量
                Random r = new Random(text.hashCode());
                for (int i = 0; i < DIM; i++) vec[i] = r.nextFloat();
                return vec;
            }

            @Override
            public List<float[]> embedBatch(List<String> texts) {
                return texts.stream().map(this::embed).toList();
            }

            @Override
            public int dimension() { return DIM; }
        };
    }

    /**
     * 默认 LLM 服务：回显上下文（仅用于开发测试）
     */
    @Bean
    @ConditionalOnProperty(name = "kb.ai.llm-provider", havingValue = "local", matchIfMissing = true)
    public LlmService defaultLlmService() {
        log.warn("使用默认 LLM 服务（回显模式），仅用于开发测试！");
        return new LlmService() {
            @Override
            public String chat(String systemPrompt, String userMessage) {
                return "[默认LLM] 收到问题: " + userMessage;
            }

            @Override
            public String chatWithContext(String systemPrompt, List<String> context, String question) {
                StringBuilder sb = new StringBuilder();
                sb.append("[默认LLM] 基于 ").append(context.size()).append(" 个文档片段回答:\n\n");
                sb.append("问题: ").append(question).append("\n\n");
                sb.append("相关内容:\n");
                for (int i = 0; i < context.size(); i++) {
                    sb.append(i + 1).append(". ").append(context.get(i), 0,
                            Math.min(100, context.get(i).length())).append("...\n");
                }
                return sb.toString();
            }
        };
    }

    /**
     * 默认向量存储：内存实现（仅用于开发测试）
     */
    @Bean
    @ConditionalOnProperty(name = "kb.vector.store-type", havingValue = "memory", matchIfMissing = true)
    public VectorStore defaultVectorStore() {
        log.warn("使用内存向量存储，仅用于开发测试！");
        return new VectorStore() {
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
                ids.forEach(id -> { vectors.remove(id); metadata.remove(id); });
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
        };
    }
}
