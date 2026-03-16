package com.company.kb.document.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.kb.common.result.R;
import com.company.kb.document.dto.DocumentRequest;
import com.company.kb.document.dto.DocumentVO;
import com.company.kb.document.service.DocumentService;
import com.company.kb.permission.enums.OperationType;
import com.company.kb.permission.service.PermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 文档管理接口
 */
@Tag(name = "文档管理", description = "文档的创建、发布、查询、删除等操作")
@RestController
@RequestMapping("/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;
    private final PermissionService permissionService;

    @Operation(summary = "创建文档", description = "创建草稿文档，需要后续调用发布接口才会建立向量索引")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "创建成功，返回文档ID",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":200,\"message\":\"success\",\"data\":1234567890}"))),
            @ApiResponse(responseCode = "400", description = "参数校验失败",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":400,\"message\":\"标题不能为空\"}"))),
            @ApiResponse(responseCode = "403", description = "无创建权限",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":403,\"message\":\"无权执行此操作: CREATE\"}")))
    })
    @PostMapping
    public R<Long> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "文档创建请求",
                    content = @Content(examples = @ExampleObject(value = """
                            {
                              "title": "Spring Boot 部署指南",
                              "content": "## 部署步骤\\n1. 打包：mvn clean package\\n2. 上传 jar 到服务器",
                              "summary": "Spring Boot 应用部署流程",
                              "categoryId": 1,
                              "permissionLevel": "INTERNAL",
                              "tags": ["spring-boot", "部署"]
                            }
                            """)))
            @Valid @RequestBody DocumentRequest request,
            @Parameter(description = "用户ID", required = true, example = "1")
            @RequestHeader("X-User-Id") Long userId) {
        permissionService.checkPermission(userId, OperationType.CREATE);
        return R.ok(documentService.createDocument(request, userId));
    }

    @Operation(summary = "发布并索引文档", description = "将草稿文档发布，同时建立向量索引用于后续检索")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "发布成功",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":200,\"message\":\"success\"}"))),
            @ApiResponse(responseCode = "404", description = "文档不存在",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":404,\"message\":\"文档不存在\"}")))
    })
    @PostMapping("/{id}/publish")
    public R<Void> publish(
            @Parameter(description = "文档ID", required = true, example = "1234567890") @PathVariable Long id,
            @Parameter(description = "用户ID", required = true, example = "1") @RequestHeader("X-User-Id") Long userId) {
        documentService.publishAndIndex(id, userId);
        return R.ok();
    }

    @Operation(summary = "文档列表", description = "分页查询文档列表，自动根据用户权限过滤不可见文档")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功",
                    content = @Content(examples = @ExampleObject(value = """
                            {
                              "code": 200,
                              "message": "success",
                              "data": {
                                "records": [{"id": 1, "title": "Spring Boot 部署指南", "status": "PUBLISHED"}],
                                "total": 1,
                                "size": 10,
                                "current": 1
                              }
                            }
                            """)))
    })
    @GetMapping
    public R<Page<DocumentVO>> list(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页数量", example = "10") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "用户ID", required = true, example = "1") @RequestHeader("X-User-Id") Long userId) {
        if (page < 1) {
            throw new com.company.kb.common.exception.BizException(400, "页码必须大于等于1");
        }
        if (size < 1 || size > 100) {
            throw new com.company.kb.common.exception.BizException(400, "每页数量必须在1-100之间");
        }
        return R.ok(documentService.listWithPermission(userId, page, size));
    }

    @Operation(summary = "文档详情", description = "获取文档完整内容，会校验用户是否有权限查看该文档")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "403", description = "无权访问该文档",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":403,\"message\":\"无权访问该文档\"}"))),
            @ApiResponse(responseCode = "404", description = "文档不存在",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":404,\"message\":\"文档不存在\"}")))
    })
    @GetMapping("/{id}")
    public R<DocumentVO> detail(
            @Parameter(description = "文档ID", required = true, example = "1234567890") @PathVariable Long id,
            @Parameter(description = "用户ID", required = true, example = "1") @RequestHeader("X-User-Id") Long userId) {
        return R.ok(documentService.getDetail(id, userId));
    }

    @Operation(summary = "删除文档", description = "逻辑删除文档并清理向量索引，仅 ADMIN 角色可执行")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "删除成功",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":200,\"message\":\"success\"}"))),
            @ApiResponse(responseCode = "403", description = "无删除权限（仅ADMIN可删除）",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":403,\"message\":\"无权执行此操作: DELETE\"}"))),
            @ApiResponse(responseCode = "404", description = "文档不存在",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":404,\"message\":\"文档不存在\"}")))
    })
    @DeleteMapping("/{id}")
    public R<Void> delete(
            @Parameter(description = "文档ID", required = true, example = "1234567890") @PathVariable Long id,
            @Parameter(description = "用户ID", required = true, example = "1") @RequestHeader("X-User-Id") Long userId) {
        permissionService.checkPermission(userId, OperationType.DELETE);
        documentService.deleteDocument(id, userId);
        return R.ok();
    }
}
