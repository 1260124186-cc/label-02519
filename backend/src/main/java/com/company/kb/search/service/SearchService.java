package com.company.kb.search.service;

import com.company.kb.ai.rag.RagPipeline;
import com.company.kb.ai.rag.RagResult;
import com.company.kb.ai.spi.VectorSearchResult;
import com.company.kb.search.dto.SearchRequest;
import com.company.kb.search.dto.SearchResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 搜索服务
 * 统一入口，支持纯检索和 RAG 两种模式
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {

    private final RagPipeline ragPipeline;

    /**
     * 执行搜索
     */
    public SearchResponse search(SearchRequest request, Long userId) {
        if (request.isUseAi()) {
            return doRagSearch(request, userId);
        } else {
            return doVectorSearch(request, userId);
        }
    }

    /**
     * RAG 模式：检索 + AI 生成
     */
    private SearchResponse doRagSearch(SearchRequest request, Long userId) {
        RagResult result = ragPipeline.execute(request.getQuery(), userId);
        return SearchResponse.builder()
                .answer(result.getAnswer())
                .sources(result.getSources())
                .build();
    }

    /**
     * 纯向量检索模式
     */
    private SearchResponse doVectorSearch(SearchRequest request, Long userId) {
        List<VectorSearchResult> results = ragPipeline.searchOnly(request.getQuery(), userId);
        List<SearchResponse.SearchHit> hits = results.stream()
                .map(r -> SearchResponse.SearchHit.builder()
                        .documentId(r.getMetadata().get("document_id") instanceof Number n
                                ? n.longValue() : null)
                        .snippet(r.getContent())
                        .score(r.getScore())
                        .build())
                .collect(Collectors.toList());
        return SearchResponse.builder()
                .hits(hits)
                .build();
    }
}
