package com.company.kb.ai.spi;

import java.util.List;

/**
 * 文档分块器抽象接口
 * <p>
 * 将长文档拆分为适合 Embedding 的文本块。
 * 可实现固定长度分块、语义分块、按段落分块等策略。
 */
public interface DocumentChunker {

    /**
     * 将文档内容分块
     *
     * @param content      文档原始内容
     * @param chunkSize    每块最大字符数
     * @param chunkOverlap 块间重叠字符数
     * @return 分块结果
     */
    List<DocumentChunk> chunk(String content, int chunkSize, int chunkOverlap);

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    class DocumentChunk {
        /** 块序号 */
        private int index;
        /** 块内容 */
        private String content;
        /** 起始字符位置 */
        private int startOffset;
        /** 结束字符位置 */
        private int endOffset;
    }
}
