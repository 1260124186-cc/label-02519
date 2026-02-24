package com.company.kb.category.controller;

import com.company.kb.category.entity.Category;
import com.company.kb.category.service.CategoryService;
import com.company.kb.common.result.R;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 分类管理接口
 */
@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @PostMapping
    public R<Long> create(@RequestBody Category category) {
        return R.ok(categoryService.create(category));
    }

    @PutMapping
    public R<Void> update(@RequestBody Category category) {
        categoryService.update(category);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return R.ok();
    }

    @GetMapping("/tree")
    public R<List<Category>> tree() {
        return R.ok(categoryService.listTree());
    }

    @GetMapping
    public R<List<Category>> list() {
        return R.ok(categoryService.listAll());
    }
}
