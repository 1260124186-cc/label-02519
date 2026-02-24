package com.company.kb.ai.spi;

import java.util.List;

/**
 * 检索结果重排序器抽象接口
 * <p>
 * 在向量检索后对结果进行二次排序，提升 RAG 回答质量。
 * 可实现 Cross-Encoder 重排序、BM25 混合排序等策略。
 */
public interface ResultReranker {

    /**
     * 对检索结果重排序
     *
     * @param query   原始查询
     * @param results 向量检索结果
     * @param topK    重排后保留数量
     * @return 重排后的结果
     */
    List<VectorSearchResult> rerank(String query, List<VectorSearchResult> results, int topK);
}
