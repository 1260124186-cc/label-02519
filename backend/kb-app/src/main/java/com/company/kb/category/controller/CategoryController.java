package com.company.kb.category.controller;

import com.company.kb.category.entity.Category;
import com.company.kb.category.service.CategoryService;
import com.company.kb.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 分类管理接口
 */
@Tag(name = "分类管理", description = """
        知识分类的树形结构管理。
        
        ## 分类层级
        - 支持无限层级的树形分类结构
        - parentId=0 表示顶级分类
        - 删除分类前需确保无子分类和关联文档
        
        ## 使用场景
        - 组织知识文档的分类体系
        - 支持按分类筛选和检索文档
        """)
@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "创建分类", description = """
            创建新的知识分类。
            
            - 设置 parentId=0 创建顶级分类
            - 设置 parentId 为已存在分类ID 创建子分类
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "创建成功，返回分类ID",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":200,\"message\":\"success\",\"data\":1}"))),
            @ApiResponse(responseCode = "400", description = "参数校验失败",
                    content = @Content(examples = {
                            @ExampleObject(name = "名称为空", value = "{\"code\":400,\"message\":\"分类名称不能为空\"}"),
                            @ExampleObject(name = "名称过长", value = "{\"code\":400,\"message\":\"分类名称过长\"}")
                    })),
            @ApiResponse(responseCode = "404", description = "父分类不存在",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":404,\"message\":\"父分类不存在\"}")))
    })
    @PostMapping
    public R<Long> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "分类创建请求",
                    content = @Content(examples = {
                            @ExampleObject(name = "创建顶级分类", value = """
                                    {"name":"技术文档","parentId":0}
                                    """),
                            @ExampleObject(name = "创建子分类", value = """
                                    {"name":"Spring Boot","parentId":1}
                                    """)
                    }))
            @RequestBody Category category) {
        return R.ok(categoryService.create(category));
    }

    @Operation(summary = "更新分类", description = """
            更新分类信息，支持修改名称和父分类。
            
            **注意事项：**
            - 不能将分类移动到其子分类下（循环引用检测）
            - 移动分类会同时移动其所有子分类
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "更新成功",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":200,\"message\":\"success\"}"))),
            @ApiResponse(responseCode = "400", description = "参数校验失败",
                    content = @Content(examples = {
                            @ExampleObject(name = "循环引用", value = "{\"code\":400,\"message\":\"不能将分类移动到其子分类下\"}"),
                            @ExampleObject(name = "名称为空", value = "{\"code\":400,\"message\":\"分类名称不能为空\"}")
                    })),
            @ApiResponse(responseCode = "404", description = "分类不存在",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":404,\"message\":\"分类不存在\"}")))
    })
    @PutMapping
    public R<Void> update(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "分类更新请求",
                    content = @Content(examples = {
                            @ExampleObject(name = "修改名称", value = """
                                    {"id":1,"name":"新名称"}
                                    """),
                            @ExampleObject(name = "移动分类", value = """
                                    {"id":2,"name":"Spring Boot","parentId":3}
                                    """)
                    }))
            @RequestBody Category category) {
        categoryService.update(category);
        return R.ok();
    }

    @Operation(summary = "删除分类", description = """
            删除指定分类。
            
            **删除条件：**
            - 分类下不能有子分类
            - 分类下不能有关联文档
            
            满足以上条件才能删除成功。
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "删除成功",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":200,\"message\":\"success\"}"))),
            @ApiResponse(responseCode = "400", description = "无法删除",
                    content = @Content(examples = {
                            @ExampleObject(name = "有子分类", value = "{\"code\":400,\"message\":\"存在子分类，无法删除\"}"),
                            @ExampleObject(name = "有关联文档", value = "{\"code\":400,\"message\":\"分类下存在文档，无法删除\"}"),
                            @ExampleObject(name = "无效ID", value = "{\"code\":400,\"message\":\"无效的分类ID\"}")
                    })),
            @ApiResponse(responseCode = "404", description = "分类不存在",
                    content = @Content(examples = @ExampleObject(value = "{\"code\":404,\"message\":\"分类不存在\"}")))
    })
    @DeleteMapping("/{id}")
    public R<Void> delete(
            @Parameter(description = "分类ID", required = true, example = "1")
            @PathVariable Long id) {
        categoryService.delete(id);
        return R.ok();
    }

    @Operation(summary = "分类树", description = """
            获取顶级分类列表。
            
            **返回说明：**
            - 仅返回 parentId=0 的顶级分类
            - 树形结构由前端根据 parentId 构建
            - 适用于分类选择器、导航菜单等场景
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功",
                    content = @Content(examples = @ExampleObject(value = """
                            {
                              "code": 200,
                              "message": "success",
                              "data": [
                                {"id": 1, "name": "技术文档", "parentId": 0},
                                {"id": 2, "name": "产品文档", "parentId": 0}
                              ]
                            }
                            """)))
    })
    @GetMapping("/tree")
    public R<List<Category>> tree() {
        return R.ok(categoryService.listTree());
    }

    @Operation(summary = "全部分类列表", description = """
            获取所有分类的扁平列表。
            
            **返回说明：**
            - 返回所有分类（包括各层级）
            - 按创建时间排序
            - 适用于需要完整分类数据的场景
            """)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功",
                    content = @Content(examples = @ExampleObject(value = """
                            {
                              "code": 200,
                              "message": "success",
                              "data": [
                                {"id": 1, "name": "技术文档", "parentId": 0},
                                {"id": 3, "name": "Spring Boot", "parentId": 1},
                                {"id": 2, "name": "产品文档", "parentId": 0}
                              ]
                            }
                            """)))
    })
    @GetMapping
    public R<List<Category>> list() {
        return R.ok(categoryService.listAll());
    }
}
