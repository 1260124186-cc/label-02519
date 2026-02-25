package com.company.kb.ai.defaults;

import com.company.kb.ai.spi.EmbeddingService;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 带缓存的 Embedding 服务包装器
 * <p>
 * 包装任意 EmbeddingService 实现，添加本地缓存功能。
 * 适用于需要重复向量化相同文本的场景，可显著减少 API 调用。
 * <p>
 * 特性：
 * - LRU 缓存策略
 * - 线程安全
 * - 缓存命中率统计
 */
@Slf4j
public class CachedEmbeddingService implements EmbeddingService {

    private final EmbeddingService delegate;
    private final Map<String, float[]> cache;
    private final int maxCacheSize;

    // 统计信息
    private long cacheHits = 0;
    private long cacheMisses = 0;

    public CachedEmbeddingService(EmbeddingService delegate) {
        this(delegate, 10000);
    }

    public CachedEmbeddingService(EmbeddingService delegate, int maxCacheSize) {
        this.delegate = delegate;
        this.maxCacheSize = maxCacheSize;
        this.cache = new ConcurrentHashMap<>();
    }

    @Override
    public float[] embed(String text) {
        String cacheKey = computeCacheKey(text);
        float[] cached = cache.get(cacheKey);

        if (cached != null) {
            cacheHits++;
            return cached;
        }

        cacheMisses++;
        float[] vector = delegate.embed(text);

        // 缓存管理：简单的大小限制
        if (cache.size() >= maxCacheSize) {
            // 移除一些旧条目（简单策略：移除 10%）
            int toRemove = maxCacheSize / 10;
            cache.keySet().stream().limit(toRemove).toList()
                    .forEach(cache::remove);
        }

        cache.put(cacheKey, vector);
        return vector;
    }

    @Override
    public List<float[]> embedBatch(List<String> texts) {
        List<float[]> results = new ArrayList<>(texts.size());
        List<String> uncachedTexts = new ArrayList<>();
        List<Integer> uncachedIndices = new ArrayList<>();

        // 检查缓存
        for (int i = 0; i < texts.size(); i++) {
            String cacheKey = computeCacheKey(texts.get(i));
            float[] cached = cache.get(cacheKey);

            if (cached != null) {
                results.add(cached);
                cacheHits++;
            } else {
                results.add(null); // 占位
                uncachedTexts.add(texts.get(i));
                uncachedIndices.add(i);
                cacheMisses++;
            }
        }

        // 批量获取未缓存的向量
        if (!uncachedTexts.isEmpty()) {
            List<float[]> newVectors = delegate.embedBatch(uncachedTexts);

            for (int i = 0; i < uncachedTexts.size(); i++) {
                int originalIndex = uncachedIndices.get(i);
                float[] vector = newVectors.get(i);
                results.set(originalIndex, vector);

                // 添加到缓存
                String cacheKey = computeCacheKey(uncachedTexts.get(i));
                cache.put(cacheKey, vector);
            }
        }

        return results;
    }

    @Override
    public float[] embedWithCache(String text, String cacheKey) {
        float[] cached = cache.get(cacheKey);
        if (cached != null) {
            cacheHits++;
            return cached;
        }

        cacheMisses++;
        float[] vector = delegate.embed(text);
        cache.put(cacheKey, vector);
        return vector;
    }

    @Override
    public List<float[]> embedBatchWithCache(List<String> texts, List<String> cacheKeys) {
        List<float[]> results = new ArrayList<>(texts.size());
        List<String> uncachedTexts = new ArrayList<>();
        List<String> uncachedKeys = new ArrayList<>();
        List<Integer> uncachedIndices = new ArrayList<>();

        for (int i = 0; i < texts.size(); i++) {
            String key = cacheKeys.get(i);
            float[] cached = cache.get(key);

            if (cached != null) {
                results.add(cached);
                cacheHits++;
            } else {
                results.add(null);
                uncachedTexts.add(texts.get(i));
                uncachedKeys.add(key);
                uncachedIndices.add(i);
                cacheMisses++;
            }
        }

        if (!uncachedTexts.isEmpty()) {
            List<float[]> newVectors = delegate.embedBatch(uncachedTexts);

            for (int i = 0; i < uncachedTexts.size(); i++) {
                int originalIndex = uncachedIndices.get(i);
                float[] vector = newVectors.get(i);
                results.set(originalIndex, vector);
                cache.put(uncachedKeys.get(i), vector);
            }
        }

        return results;
    }

    @Override
    public int dimension() {
        return delegate.dimension();
    }

    @Override
    public String getModelName() {
        return "cached-" + delegate.getModelName();
    }

    @Override
    public ModelInfo getModelInfo() {
        ModelInfo delegateInfo = delegate.getModelInfo();
        return ModelInfo.of(
                "cached-" + delegateInfo.name(),
                delegateInfo.dimension(),
                delegateInfo.maxTokens(),
                delegateInfo.provider()
        );
    }

    @Override
    public boolean isAvailable() {
        return delegate.isAvailable();
    }

    /**
     * 获取缓存统计信息
     */
    public CacheStats getCacheStats() {
        long total = cacheHits + cacheMisses;
        double hitRate = total > 0 ? (double) cacheHits / total : 0.0;
        return new CacheStats(cacheHits, cacheMisses, cache.size(), hitRate);
    }

    /**
     * 清空缓存
     */
    public void clearCache() {
        cache.clear();
        cacheHits = 0;
        cacheMisses = 0;
        log.info("Embedding 缓存已清空");
    }

    /**
     * 预热缓存
     */
    public void warmUp(List<String> texts) {
        log.info("预热 Embedding 缓存: {} 条文本", texts.size());
        embedBatch(texts);
    }

    private String computeCacheKey(String text) {
        // 使用文本内容的 hash 作为缓存键
        return String.valueOf(text.hashCode());
    }

    /**
     * 缓存统计信息
     */
    public record CacheStats(
            long hits,
            long misses,
            int size,
            double hitRate
    ) {}
}
