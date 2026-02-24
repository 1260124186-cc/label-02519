package com.company.kb.search.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 搜索请求
 */
@Data
public class SearchRequest {

    @NotBlank(message = "搜索内容不能为空")
    private String query;

    /** 是否使用 AI 生成回答（RAG 模式） */
    private boolean useAi = true;

    /** 返回结果数量 */
    private Integer topK;
}
