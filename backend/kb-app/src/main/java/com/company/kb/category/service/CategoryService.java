package com.company.kb.category.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.company.kb.category.entity.Category;
import com.company.kb.category.mapper.CategoryMapper;
import com.company.kb.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 分类服务
 */
@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryMapper categoryMapper;

    @CacheEvict(value = "categories", allEntries = true)
    public Long create(Category category) {
        categoryMapper.insert(category);
        return category.getId();
    }

    @CacheEvict(value = "categories", allEntries = true)
    public void update(Category category) {
        if (category.getId() == null) {
            throw new BizException(400, "分类ID不能为空");
        }
        if (categoryMapper.selectById(category.getId()) == null) {
            throw new BizException(404, "分类不存在");
        }
        categoryMapper.updateById(category);
    }

    @CacheEvict(value = "categories", allEntries = true)
    public void delete(Long id) {
        if (categoryMapper.selectById(id) == null) {
            throw new BizException(404, "分类不存在");
        }
        long childCount = categoryMapper.selectCount(
                new LambdaQueryWrapper<Category>().eq(Category::getParentId, id));
        if (childCount > 0) {
            throw new BizException(400, "存在子分类，无法删除");
        }
        categoryMapper.deleteById(id);
    }

    @Cacheable(value = "categories", key = "'tree'")
    public List<Category> listTree() {
        List<Category> all = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>().orderByAsc(Category::getSortOrder));
        // 递归构建树形结构
        return all.stream()
                .filter(c -> c.getParentId() == null || c.getParentId() == 0)
                .peek(parent -> parent.setChildren(buildChildren(parent.getId(), all)))
                .collect(Collectors.toList());
    }

    /**
     * 递归构建子分类
     */
    private List<Category> buildChildren(Long parentId, List<Category> all) {
        List<Category> children = all.stream()
                .filter(c -> parentId.equals(c.getParentId()))
                .peek(child -> child.setChildren(buildChildren(child.getId(), all)))
                .collect(Collectors.toList());
        return children.isEmpty() ? null : children;
    }

    @Cacheable(value = "categories", key = "'all'")
    public List<Category> listAll() {
        return categoryMapper.selectList(
                new LambdaQueryWrapper<Category>().orderByAsc(Category::getSortOrder));
    }
}
