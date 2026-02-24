package com.company.kb.category.controller;

import com.company.kb.category.entity.Category;
import com.company.kb.category.service.CategoryService;
import com.company.kb.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 分类管理接口
 */
@Tag(name = "分类管理", description = "知识分类的树形结构管理")
@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "创建分类")
    @PostMapping
    public R<Long> create(@RequestBody Category category) {
        return R.ok(categoryService.create(category));
    }

    @Operation(summary = "更新分类")
    @PutMapping
    public R<Void> update(@RequestBody Category category) {
        categoryService.update(category);
        return R.ok();
    }

    @Operation(summary = "删除分类", description = "存在子分类时无法删除")
    @DeleteMapping("/{id}")
    public R<Void> delete(@Parameter(description = "分类ID") @PathVariable Long id) {
        categoryService.delete(id);
        return R.ok();
    }

    @Operation(summary = "分类树", description = "返回顶级分类列表（树形构建交给前端）")
    @GetMapping("/tree")
    public R<List<Category>> tree() {
        return R.ok(categoryService.listTree());
    }

    @Operation(summary = "全部分类列表")
    @GetMapping
    public R<List<Category>> list() {
        return R.ok(categoryService.listAll());
    }
}
