package com.company.kb.category.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.company.kb.category.entity.Category;
import com.company.kb.category.mapper.CategoryMapper;
import com.company.kb.common.exception.BizException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryService 单元测试")
class CategoryServiceTest {

    @Mock private CategoryMapper categoryMapper;
    @InjectMocks private CategoryService categoryService;

    @Test
    @DisplayName("创建分类成功")
    void createCategory() {
        Category cat = new Category();
        cat.setName("测试分类");
        cat.setParentId(0L);
        when(categoryMapper.insert(any(Category.class))).thenAnswer(inv -> {
            Category c = inv.getArgument(0);
            c.setId(1L);
            return 1;
        });

        Long id = categoryService.create(cat);
        assertEquals(1L, id);
        verify(categoryMapper).insert(any(Category.class));
    }

    @Test
    @DisplayName("更新不存在的分类抛异常")
    void updateNonExistentCategory() {
        Category cat = new Category();
        cat.setId(999L);
        when(categoryMapper.selectById(999L)).thenReturn(null);

        assertThrows(BizException.class, () -> categoryService.update(cat));
    }

    @Test
    @DisplayName("更新存在的分类成功")
    void updateExistingCategory() {
        Category cat = new Category();
        cat.setId(1L);
        cat.setName("新名称");
        when(categoryMapper.selectById(1L)).thenReturn(cat);

        categoryService.update(cat);
        verify(categoryMapper).updateById(any(Category.class));
    }

    @Test
    @DisplayName("删除有子分类的分类抛异常")
    void deleteWithChildren() {
        when(categoryMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(3L);

        assertThrows(BizException.class, () -> categoryService.delete(1L));
        verify(categoryMapper, never()).deleteById(any(java.io.Serializable.class));
    }

    @Test
    @DisplayName("删除无子分类的分类成功")
    void deleteWithoutChildren() {
        when(categoryMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);

        categoryService.delete(1L);
        verify(categoryMapper).deleteById(any(java.io.Serializable.class));
    }

    @Test
    @DisplayName("listTree只返回顶级分类")
    void listTreeReturnsTopLevel() {
        Category top = new Category();
        top.setId(1L);
        top.setParentId(0L);
        Category child = new Category();
        child.setId(2L);
        child.setParentId(1L);
        when(categoryMapper.selectList(any())).thenReturn(List.of(top, child));

        List<Category> tree = categoryService.listTree();
        assertEquals(1, tree.size());
        assertEquals(0L, tree.get(0).getParentId());
    }
}
