package com.company.kb.permission.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.company.kb.common.enums.PermissionLevel;
import com.company.kb.permission.entity.UserPermission;
import com.company.kb.permission.mapper.PermissionMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 权限服务
 * 提供用户权限查询，用于检索阶段的前置过滤
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionService {

    private final PermissionMapper permissionMapper;
    private final ObjectMapper objectMapper;

    /**
     * 获取用户权限信息
     */
    public UserPermission getUserPermission(Long userId) {
        return permissionMapper.selectOne(
                new LambdaQueryWrapper<UserPermission>()
                        .eq(UserPermission::getUserId, userId)
        );
    }

    /**
     * 获取用户最高可访问权限级别
     */
    public PermissionLevel getMaxLevel(Long userId) {
        UserPermission perm = getUserPermission(userId);
        return perm != null ? perm.getMaxLevel() : PermissionLevel.PUBLIC;
    }

    /**
     * 获取用户允许访问的分类 ID 列表
     *
     * @return 分类 ID 列表，null 表示不限制
     */
    public List<Long> getAllowedCategories(Long userId) {
        UserPermission perm = getUserPermission(userId);
        if (perm == null || perm.getAllowedCategories() == null) {
            return null; // null = 全部可访问
        }
        try {
            return objectMapper.readValue(perm.getAllowedCategories(), new TypeReference<>() {});
        } catch (Exception e) {
            log.error("解析用户分类权限失败, userId={}", userId, e);
            return Collections.emptyList();
        }
    }

    /**
     * 构建向量检索的权限过滤条件
     * 用于 RAG 检索阶段的前置过滤
     */
    public Map<String, Object> buildVectorFilter(Long userId) {
        PermissionLevel maxLevel = getMaxLevel(userId);
        List<Long> categories = getAllowedCategories(userId);

        Map<String, Object> filter = new java.util.HashMap<>();
        filter.put("max_permission_level", maxLevel.getCode());
        if (categories != null) {
            filter.put("category_ids", categories);
        }
        return filter;
    }
}
