package com.company.kb.ai.defaults;

import com.company.kb.ai.spi.DocumentChunker;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 语义分块器：按段落/标题边界分块
 * <p>
 * 优先在 Markdown 标题、空行、句号等自然边界处切分，
 * 避免在语义中间截断。超长段落回退到固定长度分块。
 */
@Slf4j
public class SemanticDocumentChunker implements DocumentChunker {

    private static final Pattern SPLIT_PATTERN = Pattern.compile(
            "(?<=\\n#{1,6}\\s)|(?<=\\n\\n)|(?<=。)|(?<=\\.\\s)|(?<=\\n---\\n)"
    );

    @Override
    public List<DocumentChunk> chunk(String content, int chunkSize, int chunkOverlap) {
        List<DocumentChunk> chunks = new ArrayList<>();
        if (content == null || content.isEmpty()) return chunks;

        // 按语义边界拆分为段落
        String[] segments = SPLIT_PATTERN.split(content);
        StringBuilder buffer = new StringBuilder();
        int globalOffset = 0;
        int chunkIndex = 0;

        for (String segment : segments) {
            // 如果当前 buffer + segment 超过 chunkSize，先输出 buffer
            if (buffer.length() + segment.length() > chunkSize && !buffer.isEmpty()) {
                chunks.add(buildChunk(chunkIndex++, buffer.toString(),
                        globalOffset - buffer.length(), globalOffset));
                // 保留 overlap 部分
                String overlapText = buffer.length() > chunkOverlap
                        ? buffer.substring(buffer.length() - chunkOverlap)
                        : buffer.toString();
                buffer = new StringBuilder(overlapText);
            }

            // 单个 segment 超过 chunkSize，强制按固定长度切分
            if (segment.length() > chunkSize) {
                if (!buffer.isEmpty()) {
                    chunks.add(buildChunk(chunkIndex++, buffer.toString(),
                            globalOffset - buffer.length(), globalOffset));
                    buffer = new StringBuilder();
                }
                int start = 0;
                while (start < segment.length()) {
                    int end = Math.min(start + chunkSize, segment.length());
                    chunks.add(buildChunk(chunkIndex++, segment.substring(start, end),
                            globalOffset + start, globalOffset + end));
                    start += chunkSize - chunkOverlap;
                }
                globalOffset += segment.length();
                continue;
            }

            buffer.append(segment);
            globalOffset += segment.length();
        }

        // 输出剩余内容
        if (!buffer.isEmpty()) {
            chunks.add(buildChunk(chunkIndex, buffer.toString(),
                    globalOffset - buffer.length(), globalOffset));
        }

        return chunks;
    }

    private DocumentChunk buildChunk(int index, String content, int start, int end) {
        return DocumentChunk.builder()
                .index(index)
                .content(content)
                .startOffset(Math.max(0, start))
                .endOffset(end)
                .build();
    }
}
