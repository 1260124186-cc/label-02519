package com.company.kb.document.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 文档服务
 * 提供文档 CRUD、发布索引、权限过滤查询
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentMapper documentMapper;
    private final PermissionService permissionService;
    private final EmbeddingService embeddingService;
    private final VectorStore vectorStore;
    private final DocumentChunker documentChunker;
    private final ObjectMapper objectMapper;
    private final MetricsCollector metrics;

    @Value("${kb.rag.chunk-size:512}")
    private int chunkSize;

    @Value("${kb.rag.chunk-overlap:64}")
    private int chunkOverlap;

    /**
     * 创建文档（草稿）
     */
    public Long createDocument(DocumentRequest request, Long userId) {
        Document doc = new Document();
        doc.setTitle(request.getTitle());
        doc.setContent(request.getContent());
        doc.setSummary(request.getSummary());
        doc.setCategoryId(request.getCategoryId());
        doc.setPermissionLevel(request.getPermissionLevel());
        doc.setStatus(DocStatus.DRAFT);
        doc.setCreatorId(userId);

        if (request.getTags() != null && !request.getTags().isEmpty()) {
            try {
                doc.setTags(objectMapper.writeValueAsString(request.getTags()));
            } catch (JsonProcessingException e) {
                log.warn("标签序列化失败", e);
            }
        }

        documentMapper.insert(doc);
        metrics.getDocumentCreateCounter().increment();
        return doc.getId();
    }

    /**
     * 发布并异步索引文档
     */
    @CacheEvict(value = "document", key = "#docId")
    public void publishAndIndex(Long docId, Long userId) {
        Document doc = documentMapper.selectById(docId);
        if (doc == null) throw new BizException(404, "文档不存在");

        doc.setStatus(DocStatus.INDEXING);
        documentMapper.updateById(doc);

        try {
            indexDocument(doc);
            doc.setStatus(DocStatus.PUBLISHED);
            metrics.getDocumentPublishCounter().increment();
        } catch (Exception e) {
            doc.setStatus(DocStatus.INDEX_FAILED);
            log.error("文档索引失败, docId={}", docId, e);
        }
        documentMapper.updateById(doc);
    }

    /**
     * 异步重建文档索引
     */
    @Async("indexExecutor")
    @CacheEvict(value = "document", key = "#docId")
    public void asyncReindex(Long docId) {
        Document doc = documentMapper.selectById(docId);
        if (doc == null) return;

        log.info("异步重建索引, docId={}", docId);
        vectorStore.deleteByDocumentId(docId);
        try {
            indexDocument(doc);
            doc.setStatus(DocStatus.PUBLISHED);
        } catch (Exception e) {
            doc.setStatus(DocStatus.INDEX_FAILED);
            log.error("异步索引失败, docId={}", docId, e);
        }
        documentMapper.updateById(doc);
    }

    /**
     * 文档列表（带权限过滤 + 缓存）
     */
    public Page<DocumentVO> listWithPermission(Long userId, int page, int size) {
        PermissionLevel maxLevel = permissionService.getMaxLevel(userId);
        List<Long> allowedCategories = permissionService.getAllowedCategories(userId);

        LambdaQueryWrapper<Document> wrapper = new LambdaQueryWrapper<Document>()
                .eq(Document::getStatus, DocStatus.PUBLISHED)
                .le(Document::getPermissionLevel, maxLevel);

        if (allowedCategories != null && !allowedCategories.isEmpty()) {
            wrapper.in(Document::getCategoryId, allowedCategories);
        }

        wrapper.orderByDesc(Document::getCreateTime);

        Page<Document> docPage = documentMapper.selectPage(new Page<>(page, size), wrapper);
        Page<DocumentVO> voPage = new Page<>(docPage.getCurrent(), docPage.getSize(), docPage.getTotal());
        voPage.setRecords(docPage.getRecords().stream().map(this::toVO).toList());
        return voPage;
    }

    /**
     * 文档详情（带缓存）
     */
    public DocumentVO getDetail(Long docId, Long userId) {
        Document doc = getDocumentById(docId);

        PermissionLevel maxLevel = permissionService.getMaxLevel(userId);
        if (doc.getPermissionLevel().getCode() > maxLevel.getCode()) {
            throw new BizException(403, "无权访问该文档");
        }

        return toVO(doc);
    }

    /**
     * 获取文档（带缓存）
     */
    @Cacheable(value = "document", key = "#docId", unless = "#result == null")
    public Document getDocumentById(Long docId) {
        Document doc = documentMapper.selectById(docId);
        if (doc == null) throw new BizException(404, "文档不存在");
        return doc;
    }

    /**
     * 删除文档（清除缓存 + 向量索引）
     */
    @CacheEvict(value = "document", key = "#docId")
    public void deleteDocument(Long docId, Long userId) {
        Document doc = documentMapper.selectById(docId);
        if (doc == null) throw new BizException(404, "文档不存在");

        documentMapper.deleteById(docId);
        vectorStore.deleteByDocumentId(docId);
        metrics.getDocumentDeleteCounter().increment();
        log.info("文档已删除, docId={}, operator={}", docId, userId);
    }

    /**
     * 文档向量索引
     */
    private void indexDocument(Document doc) {
        List<DocumentChunker.DocumentChunk> chunks = documentChunker.chunk(doc.getContent(), chunkSize, chunkOverlap);
        if (chunks.isEmpty()) return;

        List<String> texts = chunks.stream().map(DocumentChunker.DocumentChunk::getContent).toList();
        List<float[]> vectors = embeddingService.embedBatch(texts);

        List<String> ids = new ArrayList<>();
        List<Map<String, Object>> metas = new ArrayList<>();

        for (int i = 0; i < chunks.size(); i++) {
            ids.add(doc.getId() + "_" + i);
            metas.add(Map.of(
                    "document_id", doc.getId(),
                    "category_id", doc.getCategoryId(),
                    "permission_level", doc.getPermissionLevel().getCode(),
                    "chunk_index", i,
                    "content", chunks.get(i).getContent()
            ));
        }

        vectorStore.upsertBatch(ids, vectors, metas);
        log.info("文档索引完成, docId={}, chunks={}", doc.getId(), chunks.size());
    }

    private DocumentVO toVO(Document doc) {
        DocumentVO vo = new DocumentVO();
        vo.setId(doc.getId());
        vo.setTitle(doc.getTitle());
        vo.setContent(doc.getContent());
        vo.setSummary(doc.getSummary());
        vo.setCategoryId(doc.getCategoryId());
        vo.setStatus(doc.getStatus());
        vo.setPermissionLevel(doc.getPermissionLevel());
        vo.setCreatorId(doc.getCreatorId());
        vo.setCreateTime(doc.getCreateTime());
        vo.setUpdateTime(doc.getUpdateTime());

        if (doc.getTags() != null) {
            try {
                vo.setTags(objectMapper.readValue(doc.getTags(),
                        objectMapper.getTypeFactory().constructCollectionType(List.class, String.class)));
            } catch (JsonProcessingException e) {
                log.warn("标签反序列化失败, docId={}", doc.getId());
            }
        }
        return vo;
    }
}
