package com.company.kb.ai.spi;

import java.util.List;
import java.util.Map;

/**
 * 向量数据库抽象接口
 * <p>
 * 支持 Milvus / Qdrant / PGVector / 内存实现等。
 * 通过配置切换，不绑定具体实现。
 */
public interface VectorStore {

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
     */
    void upsertBatch(List<String> ids, List<float[]> vectors, List<Map<String, Object>> metadataList);

    /**
     * 相似度检索（带权限过滤）
     *
     * @param queryVector     查询向量
     * @param topK            返回数量
     * @param scoreThreshold  最低分数阈值
     * @param metadataFilter  元数据过滤条件（权限前置过滤）
     * @return 检索结果列表
     */
    List<VectorSearchResult> search(float[] queryVector, int topK, double scoreThreshold,
                                     Map<String, Object> metadataFilter);

    /**
     * 按 ID 删除
     */
    void deleteByIds(List<String> ids);

    /**
     * 按文档 ID 删除所有关联向量
     */
    void deleteByDocumentId(Long documentId);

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
}
