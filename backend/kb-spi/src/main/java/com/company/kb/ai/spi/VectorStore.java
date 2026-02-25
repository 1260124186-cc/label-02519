package com.company.kb.ai.spi;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * 向量数据库抽象接口
 * <p>
 * 支持 Milvus / Qdrant / PGVector / Elasticsearch / 内存实现等。
 * 通过配置切换，不绑定具体实现。
 * <p>
 * 支持特性：
 * - 向量 CRUD 操作
 * - 相似度检索（带元数据过滤）
 * - 混合检索（向量 + 关键词）
 * - 索引管理
 * - 健康检查和监控
 */
public interface VectorStore {

    // ==================== 基础 CRUD 操作 ====================

    /**
     * 存储向量
     *
     * @param id       文档块唯一标识
     * @param vector   向量数据
     * @param metadata 元数据（文档ID、分类、权限级别等）
     */
    void upsert(String id, float[] vector, Map<String, Object> metadata);

    /**
     * 批量存储
     *
     * @param ids          ID 列表
     * @param vectors      向量列表
     * @param metadataList 元数据列表
     */
    void upsertBatch(List<String> ids, List<float[]> vectors, List<Map<String, Object>> metadataList);

    /**
     * 按 ID 删除
     *
     * @param ids 要删除的 ID 列表
     */
    void deleteByIds(List<String> ids);

    /**
     * 按文档 ID 删除所有关联向量
     *
     * @param documentId 文档 ID
     */
    void deleteByDocumentId(Long documentId);

    // ==================== 检索操作 ====================

    /**
     * 相似度检索（带权限过滤）
     *
     * @param queryVector    查询向量
     * @param topK           返回数量
     * @param scoreThreshold 最低分数阈值
     * @param metadataFilter 元数据过滤条件（权限前置过滤）
     * @return 检索结果列表
     */
    List<VectorSearchResult> search(float[] queryVector, int topK, double scoreThreshold,
                                     Map<String, Object> metadataFilter);

    /**
     * 简化版检索（无过滤条件）
     *
     * @param queryVector 查询向量
     * @param topK        返回数量
     * @param filter      过滤条件（可为 null）
     * @return 检索结果列表
     */
    default List<VectorSearchResult> search(float[] queryVector, int topK, Map<String, Object> filter) {
        return search(queryVector, topK, 0.0, filter);
    }

    /**
     * 混合检索（向量 + 关键词）
     * <p>
     * 结合向量相似度和关键词匹配，适用于需要精确匹配的场景。
     *
     * @param queryVector    查询向量
     * @param keywords       关键词列表
     * @param topK           返回数量
     * @param vectorWeight   向量权重 (0-1)
     * @param keywordWeight  关键词权重 (0-1)
     * @param metadataFilter 元数据过滤条件
     * @return 检索结果列表
     */
    default List<VectorSearchResult> hybridSearch(float[] queryVector, List<String> keywords,
                                                   int topK, double vectorWeight, double keywordWeight,
                                                   Map<String, Object> metadataFilter) {
        // 默认实现：仅使用向量检索
        return search(queryVector, topK, 0.0, metadataFilter);
    }

    /**
     * 按 ID 获取向量
     *
     * @param id 向量 ID
     * @return 向量数据和元数据，不存在返回 null
     */
    default VectorSearchResult getById(String id) {
        return null;
    }

    /**
     * 批量按 ID 获取向量
     *
     * @param ids ID 列表
     * @return 向量数据列表
     */
    default List<VectorSearchResult> getByIds(List<String> ids) {
        return ids.stream()
                .map(this::getById)
                .filter(r -> r != null)
                .toList();
    }

    /**
     * 按元数据条件查询
     *
     * @param filter 过滤条件
     * @param limit  返回数量限制
     * @return 匹配的向量列表
     */
    default List<VectorSearchResult> queryByMetadata(Map<String, Object> filter, int limit) {
        return List.of();
    }

    // ==================== 异步操作 ====================

    /**
     * 异步存储向量
     *
     * @param id       向量 ID
     * @param vector   向量数据
     * @param metadata 元数据
     * @return 异步结果
     */
    default CompletableFuture<Void> upsertAsync(String id, float[] vector, Map<String, Object> metadata) {
        return CompletableFuture.runAsync(() -> upsert(id, vector, metadata));
    }

    /**
     * 异步批量存储
     *
     * @param ids          ID 列表
     * @param vectors      向量列表
     * @param metadataList 元数据列表
     * @return 异步结果
     */
    default CompletableFuture<Void> upsertBatchAsync(List<String> ids, List<float[]> vectors,
                                                      List<Map<String, Object>> metadataList) {
        return CompletableFuture.runAsync(() -> upsertBatch(ids, vectors, metadataList));
    }

    /**
     * 异步检索
     *
     * @param queryVector    查询向量
     * @param topK           返回数量
     * @param metadataFilter 过滤条件
     * @return 异步结果
     */
    default CompletableFuture<List<VectorSearchResult>> searchAsync(float[] queryVector, int topK,
                                                                     Map<String, Object> metadataFilter) {
        return CompletableFuture.supplyAsync(() -> search(queryVector, topK, metadataFilter));
    }

    // ==================== 索引管理 ====================

    /**
     * 创建索引/集合
     *
     * @param config 索引配置
     */
    default void createIndex(IndexConfig config) {
        // 默认空实现
    }

    /**
     * 删除索引/集合
     *
     * @param indexName 索引名称
     */
    default void dropIndex(String indexName) {
        // 默认空实现
    }

    /**
     * 检查索引是否存在
     *
     * @param indexName 索引名称
     * @return true 表示存在
     */
    default boolean indexExists(String indexName) {
        return true;
    }

    /**
     * 获取索引信息
     *
     * @return 索引元数据
     */
    default IndexInfo getIndexInfo() {
        return new IndexInfo("default", count(), dimension(), "unknown");
    }

    /**
     * 获取向量维度
     *
     * @return 向量维度，未知返回 -1
     */
    default int dimension() {
        return -1;
    }

    // ==================== 生命周期管理 ====================

    /**
     * 初始化连接（应用启动时调用）
     */
    default void init() {
        // 默认空实现
    }

    /**
     * 关闭连接（应用关闭时调用）
     */
    default void close() {
        // 默认空实现
    }

    /**
     * 刷新索引（确保数据持久化）
     */
    default void flush() {
        // 默认空实现
    }

    // ==================== 监控和健康检查 ====================

    /**
     * 健康检查
     *
     * @return true 表示向量库连接正常
     */
    default boolean isHealthy() {
        return true;
    }

    /**
     * 获取当前存储的向量数量（用于监控）
     *
     * @return 向量数量，不支持时返回 -1
     */
    default long count() {
        return -1;
    }

    /**
     * 获取存储统计信息
     *
     * @return 统计信息
     */
    default StoreStats getStats() {
        return new StoreStats(count(), -1, -1, isHealthy());
    }

    /**
     * 获取向量库类型
     *
     * @return 向量库类型标识
     */
    default String getType() {
        return "unknown";
    }

    // ==================== 内部数据类 ====================

    /**
     * 索引配置
     */
    record IndexConfig(
            String name,
            int dimension,
            String metricType,      // COSINE, L2, IP
            Map<String, Object> extra
    ) {
        public static IndexConfig cosine(String name, int dimension) {
            return new IndexConfig(name, dimension, "COSINE", Map.of());
        }

        public static IndexConfig l2(String name, int dimension) {
            return new IndexConfig(name, dimension, "L2", Map.of());
        }
    }

    /**
     * 索引信息
     */
    record IndexInfo(
            String name,
            long vectorCount,
            int dimension,
            String metricType
    ) {}

    /**
     * 存储统计信息
     */
    record StoreStats(
            long vectorCount,
            long memoryUsageBytes,
            long diskUsageBytes,
            boolean healthy
    ) {}
}
