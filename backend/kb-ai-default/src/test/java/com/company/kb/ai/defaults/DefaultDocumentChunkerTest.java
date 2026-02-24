package com.company.kb.ai.defaults;

import com.company.kb.ai.spi.DocumentChunker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("DefaultDocumentChunker 单元测试")
class DefaultDocumentChunkerTest {

    private DefaultDocumentChunker chunker;

    @BeforeEach
    void setUp() {
        chunker = new DefaultDocumentChunker();
    }

    @Test
    @DisplayName("空内容返回空列表")
    void chunkEmptyContent() {
        List<DocumentChunker.DocumentChunk> result = chunker.chunk("", 100, 10);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("null内容返回空列表")
    void chunkNullContent() {
        List<DocumentChunker.DocumentChunk> result = chunker.chunk(null, 100, 10);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("短文本只产生一个块")
    void chunkShortContent() {
        String content = "Hello World";
        List<DocumentChunker.DocumentChunk> result = chunker.chunk(content, 100, 10);
        assertEquals(1, result.size());
        assertEquals(content, result.get(0).getContent());
        assertEquals(0, result.get(0).getIndex());
        assertEquals(0, result.get(0).getStartOffset());
        assertEquals(content.length(), result.get(0).getEndOffset());
    }

    @Test
    @DisplayName("长文本正确分块并有重叠")
    void chunkLongContentWithOverlap() {
        String content = "A".repeat(250);
        List<DocumentChunker.DocumentChunk> result = chunker.chunk(content, 100, 20);

        assertTrue(result.size() > 1);
        // 验证块序号递增
        for (int i = 0; i < result.size(); i++) {
            assertEquals(i, result.get(i).getIndex());
        }
        // 验证第一个块长度
        assertEquals(100, result.get(0).getContent().length());
        // 验证重叠：第二个块的起始位置 = chunkSize - overlap
        assertEquals(80, result.get(1).getStartOffset());
    }

    @Test
    @DisplayName("无重叠分块")
    void chunkWithoutOverlap() {
        String content = "A".repeat(200);
        List<DocumentChunker.DocumentChunk> result = chunker.chunk(content, 100, 0);
        assertEquals(2, result.size());
        assertEquals(0, result.get(0).getStartOffset());
        assertEquals(100, result.get(1).getStartOffset());
    }
}
