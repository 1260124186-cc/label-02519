package com.company.kb.ai.spi;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Embedding 服务抽象接口
 * <p>
 * 所有 Embedding 实现（OpenAI / 本地模型 / 自定义）必须实现此接口。
 * 通过 Spring 配置切换实现，禁止硬编码。
 * <p>
 * 支持特性：
 * - 单文本/批量文本向量化
 * - 异步处理
 * - 缓存支持
 * - 模型信息查询
 */
public interface EmbeddingService {

    /**
     * 将单段文本转为向量
     *
     * @param text 输入文本
     * @return 向量数组
     */
    float[] embed(String text);

    /**
     * 批量文本转向量
     *
     * @param texts 文本列表
     * @return 向量列表，顺序与输入一致
     */
    List<float[]> embedBatch(List<String> texts);

    /**
     * 向量维度
     *
     * @return 向量维度数
     */
    int dimension();

    // ==================== 高级功能（默认实现） ====================

    /**
     * 异步单文本向量化
     *
     * @param text 输入文本
     * @return 异步结果
     */
    default CompletableFuture<float[]> embedAsync(String text) {
        return CompletableFuture.supplyAsync(() -> embed(text));
    }

    /**
     * 异步批量向量化
     *
     * @param texts 文本列表
     * @return 异步结果
     */
    default CompletableFuture<List<float[]>> embedBatchAsync(List<String> texts) {
        return CompletableFuture.supplyAsync(() -> embedBatch(texts));
    }

    /**
     * 带缓存的向量化
     * <p>
     * 默认实现不使用缓存，子类可覆盖实现缓存逻辑。
     *
     * @param text     输入文本
     * @param cacheKey 缓存键（如文档ID + chunk索引）
     * @return 向量数组
     */
    default float[] embedWithCache(String text, String cacheKey) {
        return embed(text);
    }

    /**
     * 批量带缓存的向量化
     *
     * @param texts     文本列表
     * @param cacheKeys 缓存键列表
     * @return 向量列表
     */
    default List<float[]> embedBatchWithCache(List<String> texts, List<String> cacheKeys) {
        return embedBatch(texts);
    }

    /**
     * 计算两个向量的相似度
     *
     * @param vec1 向量1
     * @param vec2 向量2
     * @return 余弦相似度 [-1, 1]
     */
    default double similarity(float[] vec1, float[] vec2) {
        if (vec1.length != vec2.length) {
            throw new IllegalArgumentException("向量维度不匹配");
        }
        double dot = 0, normA = 0, normB = 0;
        for (int i = 0; i < vec1.length; i++) {
            dot += vec1[i] * vec2[i];
            normA += vec1[i] * vec1[i];
            normB += vec2[i] * vec2[i];
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB) + 1e-10);
    }

    /**
     * 获取模型名称
     *
     * @return 模型标识符
     */
    default String getModelName() {
        return "unknown";
    }

    /**
     * 获取模型信息
     *
     * @return 模型元数据
     */
    default ModelInfo getModelInfo() {
        return new ModelInfo(getModelName(), dimension(), -1, "unknown");
    }

    /**
     * 检查服务是否可用
     *
     * @return true 表示服务正常
     */
    default boolean isAvailable() {
        try {
            embed("test");
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 获取单次批量处理的最大文本数
     *
     * @return 最大批量大小，默认 100
     */
    default int getMaxBatchSize() {
        return 100;
    }

    /**
     * 获取单个文本的最大 token 数
     *
     * @return 最大 token 数，默认 8192
     */
    default int getMaxTokensPerText() {
        return 8192;
    }

    /**
     * 预处理文本（截断、清理等）
     *
     * @param text 原始文本
     * @return 处理后的文本
     */
    default String preprocessText(String text) {
        if (text == null) return "";
        // 移除多余空白
        text = text.strip().replaceAll("\\s+", " ");
        // 截断过长文本（粗略估算）
        int maxChars = getMaxTokensPerText() * 4;
        if (text.length() > maxChars) {
            text = text.substring(0, maxChars);
        }
        return text;
    }

    // ==================== 内部数据类 ====================

    /**
     * 模型信息
     */
    record ModelInfo(
            String name,
            int dimension,
            int maxTokens,
            String provider
    ) {
        public static ModelInfo of(String name, int dimension, int maxTokens, String provider) {
            return new ModelInfo(name, dimension, maxTokens, provider);
        }
    }
}
