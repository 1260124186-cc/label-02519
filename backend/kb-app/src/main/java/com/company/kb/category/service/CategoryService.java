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
        if (categoryMapper.selectById(category.getId()) == null) {
            throw new BizException(404, "分类不存在");
        }
        categoryMapper.updateById(category);
    }

    @CacheEvict(value = "categories", allEntries = true)
    public void delete(Long id) {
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
        return all.stream()
                .filter(c -> c.getParentId() == null || c.getParentId() == 0)
                .collect(Collectors.toList());
    }

    @Cacheable(value = "categories", key = "'all'")
    public List<Category> listAll() {
        return categoryMapper.selectList(
                new LambdaQueryWrapper<Category>().orderByAsc(Category::getSortOrder));
    }
}
