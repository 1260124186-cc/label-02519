package com.company.kb.ai.defaults;

import com.company.kb.ai.spi.DocumentChunker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("SemanticDocumentChunker 单元测试")
class SemanticDocumentChunkerTest {

    private SemanticDocumentChunker chunker;

    @BeforeEach
    void setUp() {
        chunker = new SemanticDocumentChunker();
    }

    @Test
    @DisplayName("空内容返回空列表")
    void emptyContent() {
        assertTrue(chunker.chunk("", 100, 10).isEmpty());
        assertTrue(chunker.chunk(null, 100, 10).isEmpty());
    }

    @Test
    @DisplayName("按段落边界分块")
    void chunkByParagraph() {
        String content = "第一段内容。\n\n第二段内容。\n\n第三段内容。";
        List<DocumentChunker.DocumentChunk> chunks = chunker.chunk(content, 20, 0);
        assertTrue(chunks.size() >= 2, "应按段落边界分块");
    }

    @Test
    @DisplayName("Markdown标题边界分块")
    void chunkByMarkdownHeading() {
        String content = "# 标题一\n内容一\n## 标题二\n内容二\n### 标题三\n内容三";
        List<DocumentChunker.DocumentChunk> chunks = chunker.chunk(content, 30, 5);
        assertTrue(chunks.size() >= 2, "应在标题边界处分块");
    }

    @Test
    @DisplayName("超长段落回退到固定长度分块")
    void fallbackToFixedLength() {
        String content = "A".repeat(500);
        List<DocumentChunker.DocumentChunk> chunks = chunker.chunk(content, 100, 10);
        assertTrue(chunks.size() > 1, "超长段落应回退到固定长度分块");
        assertEquals(100, chunks.get(0).getContent().length());
    }

    @Test
    @DisplayName("短文本只产生一个块")
    void shortContent() {
        List<DocumentChunker.DocumentChunk> chunks = chunker.chunk("短文本", 100, 10);
        assertEquals(1, chunks.size());
    }
}
