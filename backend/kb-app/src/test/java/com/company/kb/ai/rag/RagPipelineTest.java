package com.company.kb.ai.rag;

import com.company.kb.ai.spi.*;
import com.company.kb.permission.service.PermissionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RagPipeline 单元测试")
class RagPipelineTest {

    @Mock private EmbeddingService embeddingService;
    @Mock private VectorStore vectorStore;
    @Mock private LlmService llmService;
    @Mock private PermissionService permissionService;
    @Mock private ResultReranker resultReranker;

    @InjectMocks
    private RagPipeline ragPipeline;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(ragPipeline, "topK", 5);
        ReflectionTestUtils.setField(ragPipeline, "scoreThreshold", 0.7);
    }

    @Test
    @DisplayName("完整RAG流程执行成功")
    void executeFullRagPipeline() {
        float[] queryVec = {1.0f, 0.0f};
        when(embeddingService.embed("test question")).thenReturn(queryVec);
        when(permissionService.buildVectorFilter(1L)).thenReturn(Map.of("max_permission_level", 3));

        VectorSearchResult result = VectorSearchResult.builder()
                .id("1_0").score(0.95).content("relevant content")
                .metadata(Map.of("document_id", 1L, "chunk_index", 0))
                .build();
        when(vectorStore.search(eq(queryVec), eq(10), eq(0.7), any())).thenReturn(List.of(result));
        when(resultReranker.rerank(eq("test question"), any(), eq(5))).thenReturn(List.of(result));
        when(llmService.chatWithContext(any(), any(), eq("test question"))).thenReturn("AI answer");

        RagResult ragResult = ragPipeline.execute("test question", 1L);

        assertEquals("AI answer", ragResult.getAnswer());
        assertEquals(1, ragResult.getSources().size());
        assertEquals(1L, ragResult.getSources().get(0).getDocumentId());
        verify(embeddingService).embed("test question");
        verify(vectorStore).search(eq(queryVec), eq(10), eq(0.7), any());
        verify(resultReranker).rerank(eq("test question"), any(), eq(5));
        verify(llmService).chatWithContext(any(), any(), eq("test question"));
    }

    @Test
    @DisplayName("检索无结果时返回提示信息")
    void executeWithNoResults() {
        when(embeddingService.embed(any())).thenReturn(new float[]{1.0f});
        when(permissionService.buildVectorFilter(1L)).thenReturn(Map.of());
        when(vectorStore.search(any(), anyInt(), anyDouble(), any())).thenReturn(List.of());

        RagResult result = ragPipeline.execute("unknown", 1L);

        assertNotNull(result.getAnswer());
        assertTrue(result.getSources().isEmpty());
        verify(llmService, never()).chatWithContext(any(), any(), any());
    }

    @Test
    @DisplayName("searchOnly只检索不生成")
    void searchOnlyDoesNotCallLlm() {
        when(embeddingService.embed(any())).thenReturn(new float[]{1.0f});
        when(permissionService.buildVectorFilter(1L)).thenReturn(Map.of());
        when(vectorStore.search(any(), anyInt(), anyDouble(), any())).thenReturn(List.of());
        when(resultReranker.rerank(any(), any(), anyInt())).thenReturn(List.of());

        ragPipeline.searchOnly("query", 1L);

        verify(llmService, never()).chatWithContext(any(), any(), any());
        verify(llmService, never()).chat(any(), any());
    }
}
