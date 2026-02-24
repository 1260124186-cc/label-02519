package com.company.kb.integration;

import com.company.kb.ai.defaults.*;
import com.company.kb.ai.rag.RagPipeline;
import com.company.kb.ai.rag.RagResult;
import com.company.kb.ai.spi.DocumentChunker;
import com.company.kb.ai.spi.EmbeddingService;
import com.company.kb.ai.spi.VectorStore;
import com.company.kb.common.enums.PermissionLevel;
import com.company.kb.permission.entity.UserPermission;
import com.company.kb.permission.enums.UserRole;
import com.company.kb.permission.mapper.PermissionMapper;
import com.company.kb.permission.service.PermissionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * RAG 全流程集成测试
 * 使用真实的默认实现（内存向量库 + 伪Embedding + 回显LLM + 默认重排序）
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("RAG 全流程集成测试")
class RagIntegrationTest {

    @Mock private PermissionMapper permissionMapper;

    private RagPipeline ragPipeline;
    private VectorStore vectorStore;
    private EmbeddingService embeddingService;
    private DocumentChunker chunker;

    @BeforeEach
    void setUp() {
        vectorStore = new InMemoryVectorStore();
        embeddingService = new DefaultEmbeddingService();
        chunker = new DefaultDocumentChunker();

        PermissionService permissionService = new PermissionService(permissionMapper, new ObjectMapper());
        ragPipeline = new RagPipeline(embeddingService, vectorStore, new DefaultLlmService(),
                permissionService, new DefaultResultReranker());
        ReflectionTestUtils.setField(ragPipeline, "topK", 5);
        ReflectionTestUtils.setField(ragPipeline, "scoreThreshold", 0.5);

        // 设置管理员权限
        UserPermission adminPerm = new UserPermission();
        adminPerm.setUserId(1L);
        adminPerm.setRole(UserRole.ADMIN);
        adminPerm.setMaxLevel(PermissionLevel.RESTRICTED);
        when(permissionMapper.selectOne(any())).thenReturn(adminPerm);
    }

    @Test
    @DisplayName("文档索引后可通过RAG检索到")
    void indexAndSearchDocument() {
        String content = "Spring Boot 是一个快速开发框架，支持自动配置和嵌入式服务器";
        List<DocumentChunker.DocumentChunk> chunks = chunker.chunk(content, 512, 64);
        List<String> texts = chunks.stream().map(DocumentChunker.DocumentChunk::getContent).toList();
        List<float[]> vectors = embeddingService.embedBatch(texts);

        for (int i = 0; i < chunks.size(); i++) {
            Map<String, Object> meta = Map.of(
                    "document_id", 1L, "category_id", 1L,
                    "permission_level", 0, "chunk_index", i,
                    "content", chunks.get(i).getContent()
            );
            vectorStore.upsert("1_" + i, vectors.get(i), meta);
        }

        RagResult result = ragPipeline.execute(content, 1L);

        assertNotNull(result.getAnswer());
        assertFalse(result.getSources().isEmpty());
        assertEquals(1L, result.getSources().get(0).getDocumentId());
    }

    @Test
    @DisplayName("权限过滤阻止越权访问")
    void permissionFilterBlocksAccess() {
        String content = "绝密文档内容";
        float[] vec = embeddingService.embed(content);
        vectorStore.upsert("1_0", vec, Map.of(
                "document_id", 1L, "category_id", 1L,
                "permission_level", 3, "chunk_index", 0, "content", content
        ));

        UserPermission viewerPerm = new UserPermission();
        viewerPerm.setUserId(2L);
        viewerPerm.setRole(UserRole.VIEWER);
        viewerPerm.setMaxLevel(PermissionLevel.INTERNAL);
        when(permissionMapper.selectOne(any())).thenReturn(viewerPerm);

        RagResult result = ragPipeline.execute(content, 2L);
        assertTrue(result.getSources().isEmpty());
    }

    @Test
    @DisplayName("语义分块器集成测试")
    void semanticChunkerIntegration() {
        SemanticDocumentChunker semanticChunker = new SemanticDocumentChunker();
        String content = "# 标题一\n这是第一段内容。\n\n# 标题二\n这是第二段内容。";
        List<DocumentChunker.DocumentChunk> chunks = semanticChunker.chunk(content, 50, 5);

        assertFalse(chunks.isEmpty());
        // 索引并检索
        for (int i = 0; i < chunks.size(); i++) {
            float[] vec = embeddingService.embed(chunks.get(i).getContent());
            vectorStore.upsert("2_" + i, vec, Map.of(
                    "document_id", 2L, "category_id", 1L,
                    "permission_level", 0, "chunk_index", i,
                    "content", chunks.get(i).getContent()
            ));
        }

        RagResult result = ragPipeline.execute("标题一", 1L);
        assertNotNull(result.getAnswer());
    }
}
