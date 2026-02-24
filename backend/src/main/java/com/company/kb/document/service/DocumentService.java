package com.company.kb.document.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.kb.ai.spi.DocumentChunker;
import com.company.kb.ai.spi.EmbeddingService;
import com.company.kb.ai.spi.VectorStore;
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
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 文档服务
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

    @Value("${kb.rag.chunk-size:512}")
    private int chunkSize;

    @Value("${kb.rag.chunk-overlap:64}")
    private int chunkOverlap;

    /**
     * 创建文档
     */
    @Transactional
    public Long createDocument(DocumentRequest request, Long userId) {
        Document doc = new Document();
        BeanUtils.copyProperties(request, doc);
        doc.setStatus(DocStatus.DRAFT);
        doc.setCreatorId(userId);
        doc.setUpdaterId(userId);
        if (request.getTags() != null) {
            try {
                doc.setTags(objectMapper.writeValueAsString(request.getTags()));
            } catch (JsonProcessingException e) {
                throw new BizException("标签序列化失败");
            }
        }
        documentMapper.insert(doc);
        return doc.getId();
    }

    /**
     * 发布文档并建立向量索引
     */
    @Transactional
    public void publishAndIndex(Long docId, Long userId) {
        Document doc = getDocumentOrThrow(docId);
        doc.setStatus(DocStatus.INDEXING);
        doc.setUpdaterId(userId);
        documentMapper.updateById(doc);

        try {
            indexDocument(doc);
            doc.setStatus(DocStatus.PUBLISHED);
        } catch (Exception e) {
            log.error("文档索引失败, docId={}", docId, e);
            doc.setStatus(DocStatus.INDEX_FAILED);
        }
        documentMapper.updateById(doc);
    }

    /**
     * 文档向量化索引
     */
    private void indexDocument(Document doc) {
        // 1. 分块
        List<DocumentChunker.DocumentChunk> chunks =
                documentChunker.chunk(doc.getContent(), chunkSize, chunkOverlap);

        // 2. 批量 Embedding
        List<String> texts = chunks.stream()
                .map(DocumentChunker.DocumentChunk::getContent)
                .collect(Collectors.toList());
        List<float[]> vectors = embeddingService.embedBatch(texts);

        // 3. 构建元数据并存入向量库
        List<String> ids = chunks.stream()
                .map(c -> doc.getId() + "_" + c.getIndex())
                .collect(Collectors.toList());

        List<Map<String, Object>> metadataList = chunks.stream()
                .map(c -> {
                    Map<String, Object> meta = new HashMap<>();
                    meta.put("document_id", doc.getId());
                    meta.put("category_id", doc.getCategoryId());
                    meta.put("permission_level", doc.getPermissionLevel().getCode());
                    meta.put("chunk_index", c.getIndex());
                    meta.put("content", c.getContent());
                    return meta;
                })
                .collect(Collectors.toList());

        // 先删除旧索引再写入
        vectorStore.deleteByDocumentId(doc.getId());
        vectorStore.upsertBatch(ids, vectors, metadataList);

        log.info("文档索引完成, docId={}, chunks={}", doc.getId(), chunks.size());
    }

    /**
     * 带权限的分页查询
     */
    public Page<DocumentVO> listWithPermission(Long userId, int page, int size) {
        PermissionLevel maxLevel = permissionService.getMaxLevel(userId);
        List<Long> categories = permissionService.getAllowedCategories(userId);

        LambdaQueryWrapper<Document> wrapper = new LambdaQueryWrapper<Document>()
                .eq(Document::getStatus, DocStatus.PUBLISHED)
                .le(Document::getPermissionLevel, maxLevel);

        if (categories != null && !categories.isEmpty()) {
            wrapper.in(Document::getCategoryId, categories);
        }
        wrapper.orderByDesc(Document::getUpdateTime);

        Page<Document> docPage = documentMapper.selectPage(new Page<>(page, size), wrapper);

        Page<DocumentVO> voPage = new Page<>(docPage.getCurrent(), docPage.getSize(), docPage.getTotal());
        voPage.setRecords(docPage.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList()));
        return voPage;
    }

    /**
     * 获取文档详情（带权限校验）
     */
    public DocumentVO getDetail(Long docId, Long userId) {
        Document doc = getDocumentOrThrow(docId);
        PermissionLevel maxLevel = permissionService.getMaxLevel(userId);
        if (doc.getPermissionLevel().getCode() > maxLevel.getCode()) {
            throw new BizException(403, "无权访问该文档");
        }
        return toVO(doc);
    }

    /**
     * 删除文档（含向量索引清理）
     */
    @Transactional
    public void deleteDocument(Long docId, Long userId) {
        Document doc = getDocumentOrThrow(docId);
        documentMapper.deleteById(docId);
        vectorStore.deleteByDocumentId(docId);
        log.info("文档已删除, docId={}, operator={}", docId, userId);
    }

    private Document getDocumentOrThrow(Long docId) {
        Document doc = documentMapper.selectById(docId);
        if (doc == null) {
            throw new BizException(404, "文档不存在");
        }
        return doc;
    }

    private DocumentVO toVO(Document doc) {
        DocumentVO vo = new DocumentVO();
        BeanUtils.copyProperties(doc, vo);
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
