package com.company.kb.document.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.kb.common.result.R;
import com.company.kb.document.dto.DocumentRequest;
import com.company.kb.document.dto.DocumentVO;
import com.company.kb.document.service.DocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 文档管理接口
 */
@RestController
@RequestMapping("/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    /**
     * 创建文档
     */
    @PostMapping
    public R<Long> create(@Valid @RequestBody DocumentRequest request,
                          @RequestHeader("X-User-Id") Long userId) {
        return R.ok(documentService.createDocument(request, userId));
    }

    /**
     * 发布并索引文档
     */
    @PostMapping("/{id}/publish")
    public R<Void> publish(@PathVariable Long id,
                           @RequestHeader("X-User-Id") Long userId) {
        documentService.publishAndIndex(id, userId);
        return R.ok();
    }

    /**
     * 文档列表（带权限过滤）
     */
    @GetMapping
    public R<Page<DocumentVO>> list(@RequestParam(defaultValue = "1") int page,
                                     @RequestParam(defaultValue = "20") int size,
                                     @RequestHeader("X-User-Id") Long userId) {
        return R.ok(documentService.listWithPermission(userId, page, size));
    }

    /**
     * 文档详情
     */
    @GetMapping("/{id}")
    public R<DocumentVO> detail(@PathVariable Long id,
                                @RequestHeader("X-User-Id") Long userId) {
        return R.ok(documentService.getDetail(id, userId));
    }

    /**
     * 删除文档
     */
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id,
                          @RequestHeader("X-User-Id") Long userId) {
        documentService.deleteDocument(id, userId);
        return R.ok();
    }
}
