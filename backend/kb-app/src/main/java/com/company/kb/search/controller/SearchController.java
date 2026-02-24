package com.company.kb.search.controller;

import com.company.kb.common.result.R;
import com.company.kb.search.dto.SearchRequest;
import com.company.kb.search.dto.SearchResponse;
import com.company.kb.search.service.SearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 知识检索接口（支持 RAG）
 */
@Tag(name = "知识检索", description = "支持纯向量检索和 RAG 检索增强生成两种模式")
@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @Operation(summary = "知识检索 / RAG 问答",
            description = """
                    两种模式：
                    - **RAG 模式**（useAi=true）：检索相关文档 → 重排序 → LLM 生成回答，返回 answer + sources
                    - **纯检索模式**（useAi=false）：仅返回向量检索结果 hits 列表
                    
                    检索结果会根据用户权限自动过滤不可见文档。
                    """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "检索成功",
                    content = @Content(examples = {
                            @ExampleObject(name = "RAG模式响应", value = """
                                    {
                                      "code": 200,
                                      "message": "success",
                                      "data": {
                                        "answer": "Spring Boot 部署需要先打包为 jar，然后上传到服务器执行 java -jar 命令...",
                                        "sources": [
                                          {"documentId": 1234567890, "chunkIndex": 0, "score": 0.92, "snippet": "## 部署步骤..."}
                                        ]
                                      }
                                    }
                                    """),
                            @ExampleObject(name = "纯检索模式响应", value = """
                                    {
                                      "code": 200,
                                      "message": "success",
                                      "data": {
                                        "hits": [
                                          {"documentId": 1234567890, "snippet": "## 部署步骤...", "score": 0.85}
                                        ]
                                      }
                                    }
                                    """)
                    })),
            @ApiResponse(responseCode = "400", description = "参数错误",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":400,\"message\":\"搜索内容不能为空\"}"))),
            @ApiResponse(responseCode = "429", description = "请求过于频繁",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":429,\"message\":\"请求过于频繁，请稍后再试\"}")))
    })
    @PostMapping
    public R<SearchResponse> search(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "搜索请求",
                    content = @Content(examples = {
                            @ExampleObject(name = "RAG问答", value = "{\"query\":\"Spring Boot 怎么部署？\",\"useAi\":true}"),
                            @ExampleObject(name = "纯检索", value = "{\"query\":\"部署\",\"useAi\":false,\"topK\":10}")
                    }))
            @Valid @RequestBody SearchRequest request,
            @Parameter(description = "用户ID", required = true, example = "1")
            @RequestHeader("X-User-Id") Long userId) {
        return R.ok(searchService.search(request, userId));
    }
}
