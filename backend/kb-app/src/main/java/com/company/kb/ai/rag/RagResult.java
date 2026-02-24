package com.company.kb.ai.rag;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "RAG 执行结果")
public class RagResult {

    @Schema(description = "LLM 生成的回答")
    private String answer;

    @Schema(description = "引用来源列表")
    private List<Source> sources;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "引用来源")
    public static class Source {

        @Schema(description = "来源文档ID", example = "1234567890")
        private Long documentId;

        @Schema(description = "文档块序号", example = "0")
        private int chunkIndex;

        @Schema(description = "相似度分数", example = "0.92")
        private double score;

        @Schema(description = "匹配的文档片段摘要", example = "Spring Boot 部署需要...")
        private String snippet;
    }
}
