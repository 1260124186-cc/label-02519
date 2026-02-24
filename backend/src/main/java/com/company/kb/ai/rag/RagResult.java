package com.company.kb.ai.rag;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * RAG 执行结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RagResult {

    /** LLM 生成的回答 */
    private String answer;

    /** 引用来源 */
    private List<Source> sources;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Source {
        private Long documentId;
        private int chunkIndex;
        private double score;
        private String snippet;
    }
}
