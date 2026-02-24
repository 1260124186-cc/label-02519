package com.company.kb.search.service;

import com.company.kb.ai.rag.RagPipeline;
import com.company.kb.ai.rag.RagResult;
import com.company.kb.ai.spi.VectorSearchResult;
import com.company.kb.common.config.MetricsCollector;
import com.company.kb.search.dto.SearchRequest;
import com.company.kb.search.dto.SearchResponse;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SearchService 单元测试")
class SearchServiceTest {

    @Mock private RagPipeline ragPipeline;
    @Mock private MetricsCollector metrics;
    @Mock private Counter counter;
    @Mock private Timer timer;

    @InjectMocks private SearchService searchService;

    @BeforeEach
    void setUp() {
        lenient().when(metrics.getSearchRequestCounter()).thenReturn(counter);
        lenient().when(metrics.getRagRequestCounter()).thenReturn(counter);
        lenient().when(metrics.getRagEmptyResultCounter()).thenReturn(counter);
        lenient().when(metrics.getSearchExecutionTimer()).thenReturn(timer);
        lenient().when(metrics.getRagExecutionTimer()).thenReturn(timer);

        // Timer.record(Supplier) 直接执行 supplier
        lenient().when(timer.record(any(Supplier.class))).thenAnswer(invocation -> {
            Supplier<?> supplier = invocation.getArgument(0);
            return supplier.get();
        });
    }

    @Test
    @DisplayName("RAG模式返回AI回答")
    void ragModeReturnsAnswer() {
        SearchRequest request = new SearchRequest();
        request.setQuery("test");
        request.setUseAi(true);

        RagResult ragResult = RagResult.builder()
                .answer("AI answer")
                .sources(List.of(RagResult.Source.builder()
                        .documentId(1L).chunkIndex(0).score(0.9).snippet("snippet").build()))
                .build();
        when(ragPipeline.execute("test", 1L)).thenReturn(ragResult);

        SearchResponse response = searchService.search(request, 1L);

        assertEquals("AI answer", response.getAnswer());
        assertEquals(1, response.getSources().size());
    }

    @Test
    @DisplayName("纯检索模式返回hits")
    void vectorModeReturnsHits() {
        SearchRequest request = new SearchRequest();
        request.setQuery("test");
        request.setUseAi(false);

        VectorSearchResult vsr = VectorSearchResult.builder()
                .id("1_0").score(0.85).content("content")
                .metadata(Map.of("document_id", 1L))
                .build();
        when(ragPipeline.searchOnly("test", 1L)).thenReturn(List.of(vsr));

        SearchResponse response = searchService.search(request, 1L);

        assertNull(response.getAnswer());
        assertEquals(1, response.getHits().size());
        assertEquals(0.85, response.getHits().get(0).getScore());
    }
}
