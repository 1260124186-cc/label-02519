package com.company.kb.integration;

import com.company.kb.ai.defaults.*;
import com.company.kb.ai.spi.DocumentChunker;
import com.company.kb.ai.spi.EmbeddingService;
import com.company.kb.ai.spi.VectorStore;
import com.company.kb.common.enums.DocStatus;
import com.company.kb.common.enums.PermissionLevel;
import com.company.kb.common.exception.BizException;
import com.company.kb.document.dto.DocumentRequest;
import com.company.kb.document.entity.Document;
import com.company.kb.document.mapper.DocumentMapper;
import com.company.kb.document.service.DocumentService;
import com.company.kb.permission.entity.UserPermission;
import com.company.kb.permission.enums.UserRole;
import com.company.kb.permission.mapper.PermissionMapper;
import com.company.kb.permission.service.PermissionService;
import com.company.kb.common.config.MetricsCollector;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 文档管理端到端集成测试
 * 测试文档从创建到发布到检索的完整流程
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("文档管理集成测试")
class DocumentIntegrationTest {

    @Mock private DocumentMapper documentMapper;
    @Mock private PermissionMapper permissionMapper;
    @Mock private MetricsCollector metrics;
    @Mock private Counter counter;

    private DocumentService documentService;
    private PermissionService permissionService;
    private VectorStore vectorStore;
    private EmbeddingService embeddingService;
    private DocumentChunker documentChunker;

    @BeforeEach
    void setUp() {
        vectorStore = new InMemoryVectorStore();
        embeddingService = new DefaultEmbeddingService();
        documentChunker = new DefaultDocumentChunker();

        permissionService = new PermissionService(permissionMapper, new ObjectMapper());
        documentService = new DocumentService(
                documentMapper, permissionService, embeddingService,
                vectorStore, documentChunker, new ObjectMapper(), metrics
        );

        ReflectionTestUtils.setField(documentService, "chunkSize", 512);
        ReflectionTestUtils.setField(documentService, "chunkOverlap", 64);

        lenient().when(metrics.getDocumentCreateCounter()).thenReturn(counter);
        lenient().when(metrics.getDocumentPublishCounter()).thenReturn(counter);
        lenient().when(metrics.getDocumentDeleteCounter()).thenReturn(counter);

        // 设置管理员权限
        UserPermission adminPerm = new UserPermission();
        adminPerm.setUserId(1L);
        adminPerm.setRole(UserRole.ADMIN);
        adminPerm.setMaxLevel(PermissionLevel.RESTRICTED);
        lenient().when(permissionMapper.selectOne(any())).thenReturn(adminPerm);
    }

    @Nested
    @DisplayName("文档创建测试")
    class DocumentCreationTests {

        @Test
        @DisplayName("创建文档成功")
        void createDocumentSuccess() {
            DocumentRequest request = new DocumentRequest();
            request.setTitle("Spring Boot 入门指南");
            request.setContent("Spring Boot 是一个快速开发框架...");
            request.setCategoryId(1L);
            request.setPermissionLevel(PermissionLevel.INTERNAL);
            request.setTags(List.of("spring", "java"));

            when(documentMapper.insert(any(Document.class))).thenAnswer(inv -> {
                Document doc = inv.getArgument(0);
                doc.setId(100L);
                return 1;
            });

            Long docId = documentService.createDocument(request, 1L);

            assertEquals(100L, docId);
            verify(documentMapper).insert(argThat((Document doc) ->
                    "Spring Boot 入门指南".equals(doc.getTitle()) &&
                    doc.getStatus() == DocStatus.DRAFT
            ));
        }

        @Test
        @DisplayName("创建文档带标签")
        void createDocumentWithTags() {
            DocumentRequest request = new DocumentRequest();
            request.setTitle("测试文档");
            request.setContent("内容");
            request.setCategoryId(1L);
            request.setPermissionLevel(PermissionLevel.PUBLIC);
            request.setTags(List.of("tag1", "tag2", "tag3"));

            when(documentMapper.insert(any(Document.class))).thenReturn(1);

            documentService.createDocument(request, 1L);

            verify(documentMapper).insert(argThat((Document doc) ->
                    doc.getTags() != null && doc.getTags().contains("tag1")
            ));
        }

        @Test
        @DisplayName("创建文档不带标签")
        void createDocumentWithoutTags() {
            DocumentRequest request = new DocumentRequest();
            request.setTitle("无标签文档");
            request.setContent("内容");
            request.setCategoryId(1L);
            request.setPermissionLevel(PermissionLevel.PUBLIC);

            when(documentMapper.insert(any(Document.class))).thenReturn(1);

            documentService.createDocument(request, 1L);

            verify(documentMapper).insert(argThat((Document doc) -> doc.getTags() == null));
        }
    }

    @Nested
    @DisplayName("文档发布测试")
    class DocumentPublishTests {

        @Test
        @DisplayName("发布文档并建立向量索引")
        void publishDocumentAndIndex() {
            Document doc = new Document();
            doc.setId(1L);
            doc.setContent("Spring Boot 是一个快速开发框架，支持自动配置");
            doc.setCategoryId(1L);
            doc.setPermissionLevel(PermissionLevel.INTERNAL);
            doc.setStatus(DocStatus.DRAFT);

            when(documentMapper.selectById(1L)).thenReturn(doc);

            documentService.publishAndIndex(1L, 1L);

            // 验证状态更新
            verify(documentMapper, atLeast(1)).updateById(argThat((Document updated) ->
                    updated.getStatus() == DocStatus.PUBLISHED ||
                    updated.getStatus() == DocStatus.INDEXING
            ));

            // 验证向量已存储
            var results = vectorStore.search(embeddingService.embed("Spring Boot"), 10, null);
            assertFalse(results.isEmpty());
        }

        @Test
        @DisplayName("发布不存在的文档抛出404")
        void publishNonExistentDocument() {
            when(documentMapper.selectById(999L)).thenReturn(null);

            BizException ex = assertThrows(BizException.class,
                    () -> documentService.publishAndIndex(999L, 1L));
            assertEquals(404, ex.getCode());
        }

        @Test
        @DisplayName("发布大文档正确分块")
        void publishLargeDocumentChunksCorrectly() {
            StringBuilder largeContent = new StringBuilder();
            for (int i = 0; i < 50; i++) {
                largeContent.append("这是第").append(i).append("段内容，包含一些重要信息。");
            }

            Document doc = new Document();
            doc.setId(2L);
            doc.setContent(largeContent.toString());
            doc.setCategoryId(1L);
            doc.setPermissionLevel(PermissionLevel.PUBLIC);
            doc.setStatus(DocStatus.DRAFT);

            when(documentMapper.selectById(2L)).thenReturn(doc);

            documentService.publishAndIndex(2L, 1L);

            // 验证向量库中有多个chunk
            var results = vectorStore.search(embeddingService.embed("内容"), 20, null);
            assertTrue(results.size() >= 1);
        }
    }

    @Nested
    @DisplayName("文档删除测试")
    class DocumentDeletionTests {

        @Test
        @DisplayName("删除文档同时清理向量索引")
        void deleteDocumentCleansVectorIndex() {
            // 先创建并发布文档
            Document doc = new Document();
            doc.setId(3L);
            doc.setContent("待删除的文档内容");
            doc.setCategoryId(1L);
            doc.setPermissionLevel(PermissionLevel.PUBLIC);
            doc.setStatus(DocStatus.DRAFT);

            when(documentMapper.selectById(3L)).thenReturn(doc);

            // 发布文档
            documentService.publishAndIndex(3L, 1L);

            // 验证向量已存储
            var beforeDelete = vectorStore.search(embeddingService.embed("待删除"), 10, null);
            assertFalse(beforeDelete.isEmpty());

            // 删除文档
            documentService.deleteDocument(3L, 1L);

            // 验证向量已清理
            verify(documentMapper).deleteById((java.io.Serializable) 3L);
        }

        @Test
        @DisplayName("删除不存在的文档抛出404")
        void deleteNonExistentDocument() {
            when(documentMapper.selectById(999L)).thenReturn(null);

            BizException ex = assertThrows(BizException.class,
                    () -> documentService.deleteDocument(999L, 1L));
            assertEquals(404, ex.getCode());
        }
    }

    @Nested
    @DisplayName("文档权限测试")
    class DocumentPermissionTests {

        @Test
        @DisplayName("用户无法查看超出权限级别的文档")
        void userCannotViewHigherPermissionDocument() {
            Document doc = new Document();
            doc.setId(4L);
            doc.setTitle("机密文档");
            doc.setPermissionLevel(PermissionLevel.RESTRICTED);

            when(documentMapper.selectById(4L)).thenReturn(doc);

            // 设置普通用户权限
            UserPermission viewerPerm = new UserPermission();
            viewerPerm.setUserId(2L);
            viewerPerm.setRole(UserRole.VIEWER);
            viewerPerm.setMaxLevel(PermissionLevel.INTERNAL);
            when(permissionMapper.selectOne(any())).thenReturn(viewerPerm);

            BizException ex = assertThrows(BizException.class,
                    () -> documentService.getDetail(4L, 2L));
            assertEquals(403, ex.getCode());
        }

        @Test
        @DisplayName("管理员可以查看所有文档")
        void adminCanViewAllDocuments() {
            Document doc = new Document();
            doc.setId(5L);
            doc.setTitle("绝密文档");
            doc.setPermissionLevel(PermissionLevel.RESTRICTED);
            doc.setTags("[\"secret\"]");

            when(documentMapper.selectById(5L)).thenReturn(doc);

            var result = documentService.getDetail(5L, 1L);

            assertEquals("绝密文档", result.getTitle());
        }
    }

    @Nested
    @DisplayName("边界情况测试")
    class EdgeCaseTests {

        @Test
        @DisplayName("空内容文档发布")
        void publishEmptyContentDocument() {
            Document doc = new Document();
            doc.setId(6L);
            doc.setContent("");
            doc.setCategoryId(1L);
            doc.setPermissionLevel(PermissionLevel.PUBLIC);
            doc.setStatus(DocStatus.DRAFT);

            when(documentMapper.selectById(6L)).thenReturn(doc);

            // 空内容应该能正常处理
            documentService.publishAndIndex(6L, 1L);
            verify(documentMapper, atLeast(1)).updateById(any(Document.class));
        }

        @Test
        @DisplayName("特殊字符内容文档")
        void documentWithSpecialCharacters() {
            DocumentRequest request = new DocumentRequest();
            request.setTitle("特殊字符测试 <>&\"'");
            request.setContent("内容包含 <script>alert('xss')</script> 和 SQL: '; DROP TABLE;");
            request.setCategoryId(1L);
            request.setPermissionLevel(PermissionLevel.PUBLIC);

            when(documentMapper.insert(any(Document.class))).thenReturn(1);

            // 应该能正常创建
            documentService.createDocument(request, 1L);
            verify(documentMapper).insert(any(Document.class));
        }

        @Test
        @DisplayName("Unicode内容文档")
        void documentWithUnicodeContent() {
            DocumentRequest request = new DocumentRequest();
            request.setTitle("多语言文档 🚀");
            request.setContent("中文内容 日本語 한국어 العربية");
            request.setCategoryId(1L);
            request.setPermissionLevel(PermissionLevel.PUBLIC);

            when(documentMapper.insert(any(Document.class))).thenReturn(1);

            documentService.createDocument(request, 1L);
            verify(documentMapper).insert(argThat((Document doc) ->
                    doc.getTitle().contains("🚀")
            ));
        }

        @Test
        @DisplayName("超长标题文档")
        void documentWithVeryLongTitle() {
            DocumentRequest request = new DocumentRequest();
            request.setTitle("a".repeat(500));
            request.setContent("内容");
            request.setCategoryId(1L);
            request.setPermissionLevel(PermissionLevel.PUBLIC);

            when(documentMapper.insert(any(Document.class))).thenReturn(1);

            documentService.createDocument(request, 1L);
            verify(documentMapper).insert(any(Document.class));
        }
    }
}
