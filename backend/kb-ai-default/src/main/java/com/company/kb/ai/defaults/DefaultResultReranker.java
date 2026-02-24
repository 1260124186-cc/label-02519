package com.company.kb.ai.defaults;

import com.company.kb.ai.spi.ResultReranker;
import com.company.kb.ai.spi.VectorSearchResult;
import lombok.extern.slf4j.Slf4j;

import java.util.Comparator;
import java.util.List;

/**
 * 默认重排序器：基于关键词匹配度 + 向量分数的混合排序
 * <p>
 * 生产环境应替换为 Cross-Encoder 模型重排序。
 */
@Slf4j
public class DefaultResultReranker implements ResultReranker {

    @Override
    public List<VectorSearchResult> rerank(String query, List<VectorSearchResult> results, int topK) {
        if (results == null || results.isEmpty()) return results;

        String[] queryTerms = query.toLowerCase().split("\\s+");

        // 混合分数 = 0.7 * 向量分数 + 0.3 * 关键词匹配度
        List<VectorSearchResult> reranked = results.stream()
                .sorted(Comparator.comparingDouble((VectorSearchResult r) -> {
                    double keywordScore = computeKeywordScore(r.getContent(), queryTerms);
                    return -(0.7 * r.getScore() + 0.3 * keywordScore);
                }))
                .limit(topK)
                .toList();

        log.debug("重排序完成, 输入={}, 输出={}", results.size(), reranked.size());
        return reranked;
    }

    private double computeKeywordScore(String content, String[] queryTerms) {
        if (content == null || content.isEmpty()) return 0.0;
        String lower = content.toLowerCase();
        int matched = 0;
        for (String term : queryTerms) {
            if (lower.contains(term)) matched++;
        }
        return queryTerms.length > 0 ? (double) matched / queryTerms.length : 0.0;
    }
}
