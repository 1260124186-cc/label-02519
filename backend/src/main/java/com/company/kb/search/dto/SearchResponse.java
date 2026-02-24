package com.company.kb.search.dto;

import com.company.kb.ai.rag.RagResult;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 搜索响应
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchResponse {

    /** AI 生成的回答（RAG 模式下） */
    private String answer;

    /** 引用来源 */
    private List<RagResult.Source> sources;

    /** 纯检索结果（非 RAG 模式） */
    private List<SearchHit> hits;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SearchHit {
        private Long documentId;
        private String snippet;
        private double score;
    }
}
