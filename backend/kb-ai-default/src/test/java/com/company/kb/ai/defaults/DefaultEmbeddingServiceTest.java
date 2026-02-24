package com.company.kb.ai.defaults;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("DefaultEmbeddingService 单元测试")
class DefaultEmbeddingServiceTest {

    private DefaultEmbeddingService embeddingService;

    @BeforeEach
    void setUp() {
        embeddingService = new DefaultEmbeddingService();
    }

    @Test
    @DisplayName("向量维度正确")
    void dimensionIs384() {
        assertEquals(384, embeddingService.dimension());
    }

    @Test
    @DisplayName("相同文本产生相同向量")
    void sameTextSameVector() {
        float[] v1 = embeddingService.embed("hello");
        float[] v2 = embeddingService.embed("hello");
        assertArrayEquals(v1, v2);
    }

    @Test
    @DisplayName("不同文本产生不同向量")
    void differentTextDifferentVector() {
        float[] v1 = embeddingService.embed("hello");
        float[] v2 = embeddingService.embed("world");
        boolean allSame = true;
        for (int i = 0; i < v1.length; i++) {
            if (v1[i] != v2[i]) { allSame = false; break; }
        }
        assertFalse(allSame);
    }

    @Test
    @DisplayName("批量嵌入数量正确")
    void embedBatchSize() {
        List<float[]> results = embeddingService.embedBatch(List.of("a", "b", "c"));
        assertEquals(3, results.size());
        assertEquals(384, results.get(0).length);
    }
}
