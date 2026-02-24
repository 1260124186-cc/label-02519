package com.company.kb.search.controller;

import com.company.kb.common.result.R;
import com.company.kb.search.dto.SearchRequest;
import com.company.kb.search.dto.SearchResponse;
import com.company.kb.search.service.SearchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 知识检索接口（支持 RAG）
 */
@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    /**
     * 知识检索 / RAG 问答
     */
    @PostMapping
    public R<SearchResponse> search(@Valid @RequestBody SearchRequest request,
                                     @RequestHeader("X-User-Id") Long userId) {
        return R.ok(searchService.search(request, userId));
    }
}
