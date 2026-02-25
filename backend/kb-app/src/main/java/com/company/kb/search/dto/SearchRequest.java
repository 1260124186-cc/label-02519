package com.company.kb.search.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 搜索请求
 */
@Data
@Schema(description = "搜索请求参数")
public class SearchRequest {

    @NotBlank(message = "搜索内容不能为空")
    @Schema(description = "搜索关键词或问题", example = "Spring Boot 怎么部署？", requiredMode = Schema.RequiredMode.REQUIRED)
    private String query;

    @Schema(description = "是否使用 AI 生成回答（RAG 模式），false 则仅返回向量检索结果", defaultValue = "true")
    private boolean useAi = true;

    @jakarta.validation.constraints.Min(value = 0, message = "topK 不能为负数")
    @Schema(description = "返回结果数量，不传则使用系统默认值", example = "5")
    private Integer topK;
}
