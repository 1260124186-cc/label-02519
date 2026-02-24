package com.company.kb.ai.spi;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 向量检索结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VectorSearchResult {

    /** 文档块 ID */
    private String id;

    /** 相似度分数 */
    private double score;

    /** 元数据 */
    private Map<String, Object> metadata;

    /** 原始文本内容 */
    private String content;
}
