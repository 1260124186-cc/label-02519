package com.company.kb.ai.defaults;

import com.company.kb.ai.spi.DocumentChunker;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

/**
 * 默认文档分块器：按固定长度分块
 * <p>
 * 仅用于开发测试，生产环境应替换为语义分块实现。
 */
@Slf4j
public class DefaultDocumentChunker implements DocumentChunker {

    @Override
    public List<DocumentChunk> chunk(String content, int chunkSize, int chunkOverlap) {
        List<DocumentChunk> chunks = new ArrayList<>();
        if (content == null || content.isEmpty()) return chunks;

        int start = 0;
        int index = 0;
        while (start < content.length()) {
            int end = Math.min(start + chunkSize, content.length());
            chunks.add(DocumentChunk.builder()
                    .index(index++)
                    .content(content.substring(start, end))
                    .startOffset(start)
                    .endOffset(end)
                    .build());
            start += chunkSize - chunkOverlap;
        }
        return chunks;
    }
}
