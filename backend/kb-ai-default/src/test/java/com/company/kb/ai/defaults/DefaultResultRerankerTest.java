package com.company.kb.ai.defaults;

import com.company.kb.ai.spi.VectorSearchResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("DefaultResultReranker 单元测试")
class DefaultResultRerankerTest {

    private DefaultResultReranker reranker;

    @BeforeEach
    void setUp() {
        reranker = new DefaultResultReranker();
    }

    @Test
    @DisplayName("空结果返回空列表")
    void emptyResults() {
        List<VectorSearchResult> result = reranker.rerank("query", List.of(), 5);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("null结果返回null")
    void nullResults() {
        assertNull(reranker.rerank("query", null, 5));
    }

    @Test
    @DisplayName("关键词匹配度影响排序")
    void keywordMatchAffectsRanking() {
        VectorSearchResult r1 = VectorSearchResult.builder()
                .id("1").score(0.8).content("Java 编程指南").metadata(Map.of()).build();
        VectorSearchResult r2 = VectorSearchResult.builder()
                .id("2").score(0.75).content("Spring Boot 部署指南").metadata(Map.of()).build();

        // 查询 "Spring Boot"，r2 关键词匹配度更高
        List<VectorSearchResult> results = reranker.rerank("Spring Boot", List.of(r1, r2), 2);
        assertEquals(2, results.size());
        // r2 应该排在前面（关键词匹配度高）
        assertEquals("2", results.get(0).getId());
    }

    @Test
    @DisplayName("topK限制生效")
    void topKLimit() {
        List<VectorSearchResult> input = List.of(
                VectorSearchResult.builder().id("1").score(0.9).content("a").metadata(Map.of()).build(),
                VectorSearchResult.builder().id("2").score(0.8).content("b").metadata(Map.of()).build(),
                VectorSearchResult.builder().id("3").score(0.7).content("c").metadata(Map.of()).build()
        );
        List<VectorSearchResult> results = reranker.rerank("test", input, 2);
        assertEquals(2, results.size());
    }
}
