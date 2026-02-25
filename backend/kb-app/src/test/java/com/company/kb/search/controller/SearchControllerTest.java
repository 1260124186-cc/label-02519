package com.company.kb.search.controller;

import com.company.kb.ai.rag.RagResult;
import com.company.kb.common.exception.BizException;
import com.company.kb.common.exception.GlobalExceptionHandler;
import com.company.kb.search.dto.SearchResponse;
import com.company.kb.search.service.SearchService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.filter.CharacterEncodingFilter;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SearchController MockMvc 测试")
class SearchControllerTest {

    @Mock private SearchService searchService;
    @InjectMocks private SearchController searchController;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        CharacterEncodingFilter encodingFilter = new CharacterEncodingFilter("UTF-8", true);
        mockMvc = MockMvcBuilders.standaloneSetup(searchController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .addFilters(encodingFilter)
                .build();
    }

    @Nested
    @DisplayName("POST /search - RAG模式测试")
    class RagModeTests {

        @Test
        @DisplayName("RAG模式返回AI回答和来源")
        void ragModeReturnsAnswerAndSources() throws Exception {
            SearchResponse response = SearchResponse.builder()
                    .answer("Spring Boot 部署需要先打包为 jar...")
                    .sources(List.of(RagResult.Source.builder()
                            .documentId(1L).chunkIndex(0).score(0.92).snippet("## 部署步骤...").build()))
                    .build();
            when(searchService.search(any(), eq(1L))).thenReturn(response);

            mockMvc.perform(post("/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("X-User-Id", "1")
                            .content("""
                                    {"query":"Spring Boot 怎么部署？","useAi":true}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.answer").exists())
                    .andExpect(jsonPath("$.data.sources").isArray())
                    .andExpect(jsonPath("$.data.sources[0].documentId").value(1));
        }

        @Test
        @DisplayName("RAG模式无结果时返回空sources")
        void ragModeEmptyResults() throws Exception {
            SearchResponse response = SearchResponse.builder()
                    .answer("抱歉，未找到相关内容")
                    .sources(List.of())
                    .build();
            when(searchService.search(any(), eq(1L))).thenReturn(response);

            mockMvc.perform(post("/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("X-User-Id", "1")
                            .content("""
                                    {"query":"不存在的内容","useAi":true}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.sources").isEmpty());
        }
    }

    @Nested
    @DisplayName("POST /search - 纯检索模式测试")
    class VectorModeTests {

        @Test
        @DisplayName("纯检索模式返回hits列表")
        void vectorModeReturnsHits() throws Exception {
            SearchResponse response = SearchResponse.builder()
                    .hits(List.of(SearchResponse.SearchHit.builder()
                            .documentId(1L).snippet("## 部署步骤...").score(0.85).build()))
                    .build();
            when(searchService.search(any(), eq(1L))).thenReturn(response);

            mockMvc.perform(post("/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("X-User-Id", "1")
                            .content("""
                                    {"query":"部署","useAi":false,"topK":10}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.hits").isArray())
                    .andExpect(jsonPath("$.data.hits[0].score").value(0.85));
        }

        @Test
        @DisplayName("指定topK参数")
        void vectorModeWithTopK() throws Exception {
            SearchResponse response = SearchResponse.builder().hits(List.of()).build();
            when(searchService.search(any(), eq(1L))).thenReturn(response);

            mockMvc.perform(post("/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("X-User-Id", "1")
                            .content("""
                                    {"query":"test","useAi":false,"topK":5}
                                    """))
                    .andExpect(status().isOk());

            verify(searchService).search(argThat(req -> req.getTopK() == 5), eq(1L));
        }
    }

    @Nested
    @DisplayName("参数校验测试")
    class ValidationTests {

        @Test
        @DisplayName("缺少X-User-Id返回400")
        void missingUserIdHeader() throws Exception {
            mockMvc.perform(post("/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"query":"test","useAi":true}
                                    """))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("空请求体返回400")
        void emptyRequestBody() throws Exception {
            mockMvc.perform(post("/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("X-User-Id", "1")
                            .content("{}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("SQL注入检测返回400")
        void sqlInjectionDetected() throws Exception {
            when(searchService.search(any(), eq(1L)))
                    .thenThrow(new BizException(400, "搜索内容包含非法字符"));

            mockMvc.perform(post("/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("X-User-Id", "1")
                            .content("""
                                    {"query":"'; DROP TABLE documents; --","useAi":true}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("搜索内容包含非法字符"));
        }
    }

    @Nested
    @DisplayName("边界情况测试")
    class EdgeCaseTests {

        @Test
        @DisplayName("超长查询字符串")
        void veryLongQuery() throws Exception {
            String longQuery = "a".repeat(10000);
            SearchResponse response = SearchResponse.builder().hits(List.of()).build();
            when(searchService.search(any(), eq(1L))).thenReturn(response);

            mockMvc.perform(post("/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("X-User-Id", "1")
                            .content("{\"query\":\"" + longQuery + "\",\"useAi\":false}"))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("特殊字符查询")
        void specialCharactersQuery() throws Exception {
            SearchResponse response = SearchResponse.builder().hits(List.of()).build();
            when(searchService.search(any(), eq(1L))).thenReturn(response);

            mockMvc.perform(post("/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("X-User-Id", "1")
                            .content("""
                                    {"query":"测试 @#$%^&*() 中文","useAi":false}
                                    """))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("Unicode字符查询")
        void unicodeQuery() throws Exception {
            SearchResponse response = SearchResponse.builder().hits(List.of()).build();
            when(searchService.search(any(), eq(1L))).thenReturn(response);

            mockMvc.perform(post("/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("X-User-Id", "1")
                            .content("""
                                    {"query":"🚀 emoji 测试 日本語 한국어","useAi":false}
                                    """))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("topK为0时的处理")
        void topKZero() throws Exception {
            SearchResponse response = SearchResponse.builder().hits(List.of()).build();
            when(searchService.search(any(), eq(1L))).thenReturn(response);

            mockMvc.perform(post("/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("X-User-Id", "1")
                            .content("""
                                    {"query":"test","useAi":false,"topK":0}
                                    """))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("负数topK的处理")
        void negativeTopK() throws Exception {
            mockMvc.perform(post("/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("X-User-Id", "1")
                            .content("""
                                    {"query":"test","useAi":false,"topK":-1}
                                    """))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("异常处理测试")
    class ExceptionTests {

        @Test
        @DisplayName("服务层抛出业务异常")
        void serviceThrowsBizException() throws Exception {
            when(searchService.search(any(), eq(1L)))
                    .thenThrow(new BizException(500, "向量服务不可用"));

            mockMvc.perform(post("/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("X-User-Id", "1")
                            .content("""
                                    {"query":"test","useAi":true}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500));
        }

        @Test
        @DisplayName("限流返回429")
        void rateLimitExceeded() throws Exception {
            when(searchService.search(any(), eq(1L)))
                    .thenThrow(new BizException(429, "请求过于频繁，请稍后再试"));

            mockMvc.perform(post("/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("X-User-Id", "1")
                            .content("""
                                    {"query":"test","useAi":true}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(429))
                    .andExpect(jsonPath("$.message").value("请求过于频繁，请稍后再试"));
        }
    }
}
