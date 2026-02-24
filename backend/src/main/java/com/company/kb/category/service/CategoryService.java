package com.company.kb.category.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.company.kb.category.entity.Category;
import com.company.kb.category.mapper.CategoryMapper;
import com.company.kb.common.exception.BizException;
import lombok.RequiredArgsConstructor;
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

    public Long create(Category category) {
        categoryMapper.insert(category);
        return category.getId();
    }

    public void update(Category category) {
        if (categoryMapper.selectById(category.getId()) == null) {
            throw new BizException(404, "分类不存在");
        }
        categoryMapper.updateById(category);
    }

    public void delete(Long id) {
        // 检查是否有子分类
        long childCount = categoryMapper.selectCount(
                new LambdaQueryWrapper<Category>().eq(Category::getParentId, id));
        if (childCount > 0) {
            throw new BizException("存在子分类，无法删除");
        }
        categoryMapper.deleteById(id);
    }

    /**
     * 获取树形分类列表
     */
    public List<Category> listTree() {
        List<Category> all = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>().orderByAsc(Category::getSortOrder));
        // 返回顶级分类（树形构建交给前端或后续扩展）
        return all.stream()
                .filter(c -> c.getParentId() == null || c.getParentId() == 0)
                .collect(Collectors.toList());
    }

    public List<Category> listAll() {
        return categoryMapper.selectList(
                new LambdaQueryWrapper<Category>().orderByAsc(Category::getSortOrder));
    }
}
