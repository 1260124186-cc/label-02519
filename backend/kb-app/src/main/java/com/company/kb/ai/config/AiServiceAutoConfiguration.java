package com.company.kb.ai.config;

import com.company.kb.ai.spi.EmbeddingService;
import com.company.kb.ai.spi.LlmService;
import com.company.kb.ai.spi.VectorStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * AI 服务自动配置
 * <p>
 * 根据配置自动选择和初始化 AI 服务实现。
 * 支持多种 LLM、Embedding 和向量数据库的灵活切换。
 * <p>
 * 配置示例：
 * <pre>
 * kb:
 *   ai:
 *     llm:
 *       provider: openai  # openai, ollama, default
 *     embedding:
 *       provider: openai  # openai, ollama, default
 *     vector:
 *       provider: qdrant  # qdrant, milvus, pgvector, memory
 * </pre>
 */
@Slf4j
@Configuration
public class AiServiceAutoConfiguration {

    @Value("${kb.ai.llm.provider:default}")
    private String llmProvider;

    @Value("${kb.ai.embedding.provider:default}")
    private String embeddingProvider;

    @Value("${kb.ai.vector.provider:memory}")
    private String vectorProvider;

    /**
     * AI 服务工厂 Bean
     * <p>
     * 提供统一的服务获取入口，支持运行时切换。
     */
    @Bean
    public AiServiceFactory aiServiceFactory(
            Optional<List<LlmService>> llmServices,
            Optional<List<EmbeddingService>> embeddingServices,
            Optional<List<VectorStore>> vectorStores) {

        return new AiServiceFactory(
                llmServices.orElse(List.of()),
                embeddingServices.orElse(List.of()),
                vectorStores.orElse(List.of())
        );
    }

    /**
     * AI 服务工厂
     * <p>
     * 管理所有 AI 服务实例，支持：
     * - 按类型获取服务
     * - 服务健康检查
     * - 服务切换
     */
    public static class AiServiceFactory {

        private final Map<String, LlmService> llmServiceMap;
        private final Map<String, EmbeddingService> embeddingServiceMap;
        private final Map<String, VectorStore> vectorStoreMap;

        private volatile String activeLlmProvider;
        private volatile String activeEmbeddingProvider;
        private volatile String activeVectorProvider;

        public AiServiceFactory(List<LlmService> llmServices,
                                 List<EmbeddingService> embeddingServices,
                                 List<VectorStore> vectorStores) {
            this.llmServiceMap = new java.util.HashMap<>();
            this.embeddingServiceMap = new java.util.HashMap<>();
            this.vectorStoreMap = new java.util.HashMap<>();

            // 注册服务
            llmServices.forEach(s -> llmServiceMap.put(s.getModelName(), s));
            embeddingServices.forEach(s -> embeddingServiceMap.put(s.getModelName(), s));
            vectorStores.forEach(s -> vectorStoreMap.put(s.getType(), s));

            log.info("AI 服务工厂初始化完成: LLM={}, Embedding={}, Vector={}",
                    llmServiceMap.keySet(), embeddingServiceMap.keySet(), vectorStoreMap.keySet());
        }

        /**
         * 获取当前激活的 LLM 服务
         */
        public LlmService getLlmService() {
            if (activeLlmProvider != null && llmServiceMap.containsKey(activeLlmProvider)) {
                return llmServiceMap.get(activeLlmProvider);
            }
            return llmServiceMap.values().stream().findFirst().orElse(null);
        }

        /**
         * 获取指定的 LLM 服务
         */
        public LlmService getLlmService(String provider) {
            return llmServiceMap.get(provider);
        }

        /**
         * 获取当前激活的 Embedding 服务
         */
        public EmbeddingService getEmbeddingService() {
            if (activeEmbeddingProvider != null && embeddingServiceMap.containsKey(activeEmbeddingProvider)) {
                return embeddingServiceMap.get(activeEmbeddingProvider);
            }
            return embeddingServiceMap.values().stream().findFirst().orElse(null);
        }

        /**
         * 获取指定的 Embedding 服务
         */
        public EmbeddingService getEmbeddingService(String provider) {
            return embeddingServiceMap.get(provider);
        }

        /**
         * 获取当前激活的向量存储
         */
        public VectorStore getVectorStore() {
            if (activeVectorProvider != null && vectorStoreMap.containsKey(activeVectorProvider)) {
                return vectorStoreMap.get(activeVectorProvider);
            }
            return vectorStoreMap.values().stream().findFirst().orElse(null);
        }

        /**
         * 获取指定的向量存储
         */
        public VectorStore getVectorStore(String provider) {
            return vectorStoreMap.get(provider);
        }

        /**
         * 切换 LLM 服务
         */
        public void switchLlmProvider(String provider) {
            if (llmServiceMap.containsKey(provider)) {
                this.activeLlmProvider = provider;
                log.info("切换 LLM 服务: {}", provider);
            } else {
                throw new IllegalArgumentException("未知的 LLM 服务: " + provider);
            }
        }

        /**
         * 切换 Embedding 服务
         */
        public void switchEmbeddingProvider(String provider) {
            if (embeddingServiceMap.containsKey(provider)) {
                this.activeEmbeddingProvider = provider;
                log.info("切换 Embedding 服务: {}", provider);
            } else {
                throw new IllegalArgumentException("未知的 Embedding 服务: " + provider);
            }
        }

        /**
         * 切换向量存储
         */
        public void switchVectorProvider(String provider) {
            if (vectorStoreMap.containsKey(provider)) {
                this.activeVectorProvider = provider;
                log.info("切换向量存储: {}", provider);
            } else {
                throw new IllegalArgumentException("未知的向量存储: " + provider);
            }
        }

        /**
         * 获取所有服务的健康状态
         */
        public Map<String, Boolean> getHealthStatus() {
            Map<String, Boolean> status = new java.util.HashMap<>();

            llmServiceMap.forEach((name, service) ->
                    status.put("llm." + name, service.isAvailable()));
            embeddingServiceMap.forEach((name, service) ->
                    status.put("embedding." + name, service.isAvailable()));
            vectorStoreMap.forEach((name, store) ->
                    status.put("vector." + name, store.isHealthy()));

            return status;
        }

        /**
         * 获取服务统计信息
         */
        public Map<String, Object> getStats() {
            Map<String, Object> stats = new java.util.HashMap<>();

            stats.put("llm_providers", llmServiceMap.keySet());
            stats.put("embedding_providers", embeddingServiceMap.keySet());
            stats.put("vector_providers", vectorStoreMap.keySet());

            stats.put("active_llm", activeLlmProvider);
            stats.put("active_embedding", activeEmbeddingProvider);
            stats.put("active_vector", activeVectorProvider);

            // 向量存储统计
            vectorStoreMap.forEach((name, store) -> {
                stats.put("vector." + name + ".count", store.count());
                stats.put("vector." + name + ".healthy", store.isHealthy());
            });

            return stats;
        }
    }
}
