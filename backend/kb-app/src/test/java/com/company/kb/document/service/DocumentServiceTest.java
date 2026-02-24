package com.company.kb.document.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.kb.ai.spi.DocumentChunker;
import com.company.kb.ai.spi.EmbeddingService;
import com.company.kb.ai.spi.VectorStore;
import com.company.kb.common.config.MetricsCollector;
import com.company.kb.common.enums.DocStatus;
import com.company.kb.common.enums.PermissionLevel;
import com.company.kb.common.exception.BizException;
import com.company.kb.document.dto.DocumentRequest;
import com.company.kb.document.dto.DocumentVO;
import com.company.kb.document.entity.Document;
import com.company.kb.document.mapper.DocumentMapper;
import com.company.kb.permission.service.PermissionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DocumentService 单元测试")
class DocumentServiceTest {

    @Mock private DocumentMapper documentMapper;
    @Mock private PermissionService permissionService;
    @Mock private EmbeddingService embeddingService;
    @Mock private VectorStore vectorStore;
    @Mock private DocumentChunker documentChunker;
    @Mock private MetricsCollector metrics;
    @Mock private Counter counter;
    @Spy  private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks private DocumentService documentService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(documentService, "chunkSize", 512);
        ReflectionTestUtils.setField(documentService, "chunkOverlap", 64);
        lenient().when(metrics.getDocumentCreateCounter()).thenReturn(counter);
        lenient().when(metrics.getDocumentPublishCounter()).thenReturn(counter);
        lenient().when(metrics.getDocumentDeleteCounter()).thenReturn(counter);
    }

    @Test
    @DisplayName("创建文档成功")
    void createDocument() {
        DocumentRequest req = new DocumentRequest();
        req.setTitle("测试标题");
        req.setContent("测试内容");
        req.setCategoryId(1L);
        req.setPermissionLevel(PermissionLevel.INTERNAL);
        req.setTags(List.of("tag1", "tag2"));

        when(documentMapper.insert(any(Document.class))).thenAnswer(inv -> {
            Document doc = inv.getArgument(0);
            doc.setId(100L);
            return 1;
        });

        Long id = documentService.createDocument(req, 1L);
        assertEquals(100L, id);
        verify(documentMapper).insert(any(Document.class));
        verify(counter).increment();
    }

    @Test
    @DisplayName("创建文档-无标签")
    void createDocumentWithoutTags() {
        DocumentRequest req = new DocumentRequest();
        req.setTitle("标题");
        req.setContent("内容");
        req.setCategoryId(1L);
        req.setPermissionLevel(PermissionLevel.PUBLIC);

        when(documentMapper.insert(any(Document.class))).thenReturn(1);

        documentService.createDocument(req, 1L);
        verify(documentMapper).insert(argThat((Document doc) -> doc.getTags() == null));
    }

    @Test
    @DisplayName("发布不存在的文档抛404")
    void publishNonExistentDoc() {
        when(documentMapper.selectById(999L)).thenReturn(null);
        assertThrows(BizException.class, () -> documentService.publishAndIndex(999L, 1L));
    }

    @Test
    @DisplayName("发布文档成功-状态变为PUBLISHED")
    void publishDocumentSuccess() {
        Document doc = new Document();
        doc.setId(1L);
        doc.setContent("测试内容");
        doc.setCategoryId(1L);
        doc.setPermissionLevel(PermissionLevel.INTERNAL);
        doc.setStatus(DocStatus.DRAFT);

        when(documentMapper.selectById(1L)).thenReturn(doc);
        when(documentChunker.chunk(any(), anyInt(), anyInt())).thenReturn(List.of(
                DocumentChunker.DocumentChunk.builder().index(0).content("测试内容").startOffset(0).endOffset(4).build()
        ));
        when(embeddingService.embedBatch(any())).thenReturn(List.of(new float[]{1.0f}));

        documentService.publishAndIndex(1L, 1L);

        verify(documentMapper, times(2)).updateById(argThat((Document updated) ->
                updated.getStatus() == DocStatus.PUBLISHED || updated.getStatus() == DocStatus.INDEXING));
    }

    @Test
    @DisplayName("文档详情-不存在抛404")
    void getDetailNotFound() {
        when(documentMapper.selectById(999L)).thenReturn(null);
        assertThrows(BizException.class, () -> documentService.getDetail(999L, 1L));
    }

    @Test
    @DisplayName("文档详情-权限不足抛403")
    void getDetailForbidden() {
        Document doc = new Document();
        doc.setId(1L);
        doc.setPermissionLevel(PermissionLevel.RESTRICTED);
        when(documentMapper.selectById(1L)).thenReturn(doc);
        when(permissionService.getMaxLevel(2L)).thenReturn(PermissionLevel.INTERNAL);

        BizException ex = assertThrows(BizException.class, () -> documentService.getDetail(1L, 2L));
        assertEquals(403, ex.getCode());
    }

    @Test
    @DisplayName("文档详情-正常返回含标签")
    void getDetailWithTags() {
        Document doc = new Document();
        doc.setId(1L);
        doc.setTitle("标题");
        doc.setPermissionLevel(PermissionLevel.INTERNAL);
        doc.setTags("[\"tag1\",\"tag2\"]");
        when(documentMapper.selectById(1L)).thenReturn(doc);
        when(permissionService.getMaxLevel(1L)).thenReturn(PermissionLevel.RESTRICTED);

        DocumentVO vo = documentService.getDetail(1L, 1L);
        assertEquals("标题", vo.getTitle());
        assertEquals(List.of("tag1", "tag2"), vo.getTags());
    }

    @Test
    @DisplayName("删除不存在的文档抛404")
    void deleteNotFound() {
        when(documentMapper.selectById(999L)).thenReturn(null);
        assertThrows(BizException.class, () -> documentService.deleteDocument(999L, 1L));
    }

    @Test
    @DisplayName("删除文档-清理向量索引")
    void deleteDocumentCleansVector() {
        Document doc = new Document();
        doc.setId(1L);
        when(documentMapper.selectById(1L)).thenReturn(doc);

        documentService.deleteDocument(1L, 1L);

        verify(documentMapper).deleteById((java.io.Serializable) 1L);
        verify(vectorStore).deleteByDocumentId(1L);
        verify(counter).increment();
    }

    @Test
    @DisplayName("文档列表-权限过滤")
    void listWithPermission() {
        when(permissionService.getMaxLevel(1L)).thenReturn(PermissionLevel.RESTRICTED);
        when(permissionService.getAllowedCategories(1L)).thenReturn(null);
        when(documentMapper.selectPage(any(), any())).thenReturn(new Page<Document>().setRecords(List.of()));

        Page<DocumentVO> result = documentService.listWithPermission(1L, 1, 10);
        assertNotNull(result);
        verify(permissionService).getMaxLevel(1L);
    }
}
