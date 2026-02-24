package com.company.kb.permission.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.company.kb.common.enums.PermissionLevel;
import com.company.kb.common.exception.BizException;
import com.company.kb.permission.entity.UserPermission;
import com.company.kb.permission.enums.OperationType;
import com.company.kb.permission.enums.UserRole;
import com.company.kb.permission.mapper.PermissionMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * 权限服务
 * 提供 RBAC 角色权限校验、操作级权限控制、权限缓存
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionService {

    private final PermissionMapper permissionMapper;
    private final ObjectMapper objectMapper;

    /** 权限缓存：userId -> (permission, expireTime) */
    private final ConcurrentHashMap<Long, CachedPermission> permissionCache = new ConcurrentHashMap<>();
    private static final long CACHE_TTL_MS = TimeUnit.MINUTES.toMillis(5);

    /** 角色 -> 允许的操作映射 */
    private static final Map<UserRole, Set<OperationType>> ROLE_OPERATIONS = Map.of(
            UserRole.VIEWER, Set.of(OperationType.VIEW),
            UserRole.EDITOR, Set.of(OperationType.VIEW, OperationType.CREATE, OperationType.EDIT, OperationType.PUBLISH),
            UserRole.ADMIN, EnumSet.allOf(OperationType.class)
    );

    /**
     * 获取用户权限信息（带缓存）
     */
    public UserPermission getUserPermission(Long userId) {
        CachedPermission cached = permissionCache.get(userId);
        if (cached != null && !cached.isExpired()) {
            return cached.permission;
        }

        UserPermission perm = permissionMapper.selectOne(
                new LambdaQueryWrapper<UserPermission>()
                        .eq(UserPermission::getUserId, userId)
        );

        if (perm != null) {
            permissionCache.put(userId, new CachedPermission(perm));
        }
        return perm;
    }

    /**
     * 获取用户最高可访问权限级别
     */
    public PermissionLevel getMaxLevel(Long userId) {
        UserPermission perm = getUserPermission(userId);
        return perm != null ? perm.getMaxLevel() : PermissionLevel.PUBLIC;
    }

    /**
     * 获取用户角色
     */
    public UserRole getUserRole(Long userId) {
        UserPermission perm = getUserPermission(userId);
        return perm != null && perm.getRole() != null ? perm.getRole() : UserRole.VIEWER;
    }

    /**
     * 检查用户是否有指定操作权限
     *
     * @param userId    用户 ID
     * @param operation 操作类型
     * @return true 表示有权限
     */
    public boolean hasPermission(Long userId, OperationType operation) {
        UserRole role = getUserRole(userId);
        Set<OperationType> allowed = ROLE_OPERATIONS.getOrDefault(role, Set.of());
        return allowed.contains(operation);
    }

    /**
     * 校验操作权限，无权限时抛出异常
     */
    public void checkPermission(Long userId, OperationType operation) {
        if (!hasPermission(userId, operation)) {
            throw new BizException(403, "无权执行此操作: " + operation.name());
        }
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

        Map<String, Object> filter = new HashMap<>();
        filter.put("max_permission_level", maxLevel.getCode());
        if (categories != null) {
            filter.put("category_ids", categories);
        }
        return filter;
    }

    /**
     * 清除指定用户的权限缓存
     */
    public void evictCache(Long userId) {
        permissionCache.remove(userId);
    }

    /**
     * 清除所有权限缓存
     */
    public void evictAllCache() {
        permissionCache.clear();
    }

    /**
     * 权限缓存条目
     */
    private static class CachedPermission {
        final UserPermission permission;
        final long expireTime;

        CachedPermission(UserPermission permission) {
            this.permission = permission;
            this.expireTime = System.currentTimeMillis() + CACHE_TTL_MS;
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expireTime;
        }
    }
}
