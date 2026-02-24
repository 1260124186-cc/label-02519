package com.company.kb.search.dto;

import com.company.kb.ai.rag.RagResult;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "搜索响应结果")
public class SearchResponse {

    @Schema(description = "AI 生成的回答（仅 RAG 模式下返回）",
            example = "Spring Boot 部署需要先打包为 jar，然后上传到服务器执行 java -jar 命令...")
    private String answer;

    @Schema(description = "引用来源列表（RAG 模式下返回）")
    private List<RagResult.Source> sources;

    @Schema(description = "纯检索结果列表（非 RAG 模式下返回）")
    private List<SearchHit> hits;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "检索命中结果")
    public static class SearchHit {

        @Schema(description = "文档ID", example = "1234567890")
        private Long documentId;

        @Schema(description = "匹配的文档片段", example = "## 部署步骤\n1. 打包：mvn clean package...")
        private String snippet;

        @Schema(description = "相似度分数（0-1）", example = "0.85")
        private double score;
    }
}
