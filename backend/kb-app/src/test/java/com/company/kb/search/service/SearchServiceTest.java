package com.company.kb.search.service;

import com.company.kb.ai.rag.RagPipeline;
import com.company.kb.ai.rag.RagResult;
import com.company.kb.ai.spi.VectorSearchResult;
import com.company.kb.common.config.MetricsCollector;
import com.company.kb.common.exception.BizException;
import com.company.kb.search.dto.SearchRequest;
import com.company.kb.search.dto.SearchResponse;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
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

    @Nested
    @DisplayName("RAG模式测试")
    class RagModeTests {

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
            verify(metrics).getRagRequestCounter();
        }

        @Test
        @DisplayName("RAG模式空结果触发计数器")
        void ragModeEmptyResultIncrementsCounter() {
            SearchRequest request = new SearchRequest();
            request.setQuery("no results");
            request.setUseAi(true);

            RagResult ragResult = RagResult.builder()
                    .answer("未找到相关内容")
                    .sources(Collections.emptyList())
                    .build();
            when(ragPipeline.execute("no results", 1L)).thenReturn(ragResult);

            searchService.search(request, 1L);

            verify(metrics).getRagEmptyResultCounter();
            verify(counter, atLeast(1)).increment();
        }

        @Test
        @DisplayName("RAG模式返回多个来源")
        void ragModeReturnsMultipleSources() {
            SearchRequest request = new SearchRequest();
            request.setQuery("Spring Boot");
            request.setUseAi(true);

            RagResult ragResult = RagResult.builder()
                    .answer("Spring Boot 是一个快速开发框架...")
                    .sources(List.of(
                            RagResult.Source.builder().documentId(1L).chunkIndex(0).score(0.95).snippet("snippet1").build(),
                            RagResult.Source.builder().documentId(2L).chunkIndex(0).score(0.88).snippet("snippet2").build(),
                            RagResult.Source.builder().documentId(3L).chunkIndex(1).score(0.82).snippet("snippet3").build()
                    ))
                    .build();
            when(ragPipeline.execute("Spring Boot", 1L)).thenReturn(ragResult);

            SearchResponse response = searchService.search(request, 1L);

            assertEquals(3, response.getSources().size());
            assertEquals(0.95, response.getSources().get(0).getScore());
        }
    }

    @Nested
    @DisplayName("纯检索模式测试")
    class VectorModeTests {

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

        @Test
        @DisplayName("纯检索模式返回空结果")
        void vectorModeReturnsEmptyHits() {
            SearchRequest request = new SearchRequest();
            request.setQuery("nonexistent");
            request.setUseAi(false);

            when(ragPipeline.searchOnly("nonexistent", 1L)).thenReturn(Collections.emptyList());

            SearchResponse response = searchService.search(request, 1L);

            assertNull(response.getAnswer());
            assertTrue(response.getHits().isEmpty());
        }

        @Test
        @DisplayName("纯检索模式返回多个hits")
        void vectorModeReturnsMultipleHits() {
            SearchRequest request = new SearchRequest();
            request.setQuery("Java");
            request.setUseAi(false);

            List<VectorSearchResult> results = List.of(
                    VectorSearchResult.builder().id("1_0").score(0.92).content("Java基础").metadata(Map.of("document_id", 1L)).build(),
                    VectorSearchResult.builder().id("2_0").score(0.85).content("Java进阶").metadata(Map.of("document_id", 2L)).build(),
                    VectorSearchResult.builder().id("3_0").score(0.78).content("Java框架").metadata(Map.of("document_id", 3L)).build()
            );
            when(ragPipeline.searchOnly("Java", 1L)).thenReturn(results);

            SearchResponse response = searchService.search(request, 1L);

            assertEquals(3, response.getHits().size());
            assertEquals(0.92, response.getHits().get(0).getScore());
            assertEquals("Java基础", response.getHits().get(0).getSnippet());
        }

        @Test
        @DisplayName("metadata中document_id为非Number类型时返回null")
        void vectorModeHandlesNonNumberDocumentId() {
            SearchRequest request = new SearchRequest();
            request.setQuery("test");
            request.setUseAi(false);

            VectorSearchResult vsr = VectorSearchResult.builder()
                    .id("1_0").score(0.85).content("content")
                    .metadata(Map.of("document_id", "invalid"))
                    .build();
            when(ragPipeline.searchOnly("test", 1L)).thenReturn(List.of(vsr));

            SearchResponse response = searchService.search(request, 1L);

            assertNull(response.getHits().get(0).getDocumentId());
        }
    }

    @Nested
    @DisplayName("安全检查测试")
    class SecurityTests {

        @ParameterizedTest
        @ValueSource(strings = {
                "'; DROP TABLE documents; --",
                "1 OR 1=1",
                "UNION SELECT * FROM users"
        })
        @DisplayName("SQL注入检测抛出异常")
        void sqlInjectionDetected(String maliciousQuery) {
            SearchRequest request = new SearchRequest();
            request.setQuery(maliciousQuery);
            request.setUseAi(true);

            // 假设 SqlInjectionChecker 会检测到这些恶意输入
            // 这里测试服务层是否正确处理
            assertThrows(BizException.class, () -> searchService.search(request, 1L));
        }
    }

    @Nested
    @DisplayName("指标收集测试")
    class MetricsTests {

        @Test
        @DisplayName("每次搜索都增加请求计数器")
        void searchIncrementsRequestCounter() {
            SearchRequest request = new SearchRequest();
            request.setQuery("test");
            request.setUseAi(false);

            when(ragPipeline.searchOnly("test", 1L)).thenReturn(Collections.emptyList());

            searchService.search(request, 1L);

            verify(metrics).getSearchRequestCounter();
            verify(counter).increment();
        }

        @Test
        @DisplayName("RAG模式使用正确的Timer")
        void ragModeUsesCorrectTimer() {
            SearchRequest request = new SearchRequest();
            request.setQuery("test");
            request.setUseAi(true);

            RagResult ragResult = RagResult.builder()
                    .answer("answer")
                    .sources(List.of())
                    .build();
            when(ragPipeline.execute("test", 1L)).thenReturn(ragResult);

            searchService.search(request, 1L);

            verify(metrics).getSearchExecutionTimer();
            verify(metrics).getRagExecutionTimer();
        }
    }

    @Nested
    @DisplayName("边界情况测试")
    class EdgeCaseTests {

        @Test
        @DisplayName("处理超长查询字符串")
        void handleVeryLongQuery() {
            SearchRequest request = new SearchRequest();
            request.setQuery("a".repeat(10000));
            request.setUseAi(false);

            when(ragPipeline.searchOnly(anyString(), eq(1L))).thenReturn(Collections.emptyList());

            SearchResponse response = searchService.search(request, 1L);
            assertNotNull(response);
        }

        @Test
        @DisplayName("处理Unicode字符查询")
        void handleUnicodeQuery() {
            SearchRequest request = new SearchRequest();
            request.setQuery("中文测试 日本語 한국어 🚀");
            request.setUseAi(false);

            when(ragPipeline.searchOnly(anyString(), eq(1L))).thenReturn(Collections.emptyList());

            SearchResponse response = searchService.search(request, 1L);
            assertNotNull(response);
        }

        @Test
        @DisplayName("处理空白字符查询")
        void handleWhitespaceQuery() {
            SearchRequest request = new SearchRequest();
            request.setQuery("   \t\n   ");
            request.setUseAi(false);

            when(ragPipeline.searchOnly(anyString(), eq(1L))).thenReturn(Collections.emptyList());

            SearchResponse response = searchService.search(request, 1L);
            assertNotNull(response);
        }
    }
}
