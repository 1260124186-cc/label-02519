package com.company.kb.permission.service;

import com.company.kb.common.enums.PermissionLevel;
import com.company.kb.permission.entity.UserPermission;
import com.company.kb.permission.enums.OperationType;
import com.company.kb.permission.enums.UserRole;
import com.company.kb.permission.mapper.PermissionMapper;
import com.company.kb.common.exception.BizException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("PermissionService 单元测试")
class PermissionServiceTest {

    @Mock private PermissionMapper permissionMapper;
    @Spy private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private PermissionService permissionService;

    private UserPermission adminPerm;
    private UserPermission viewerPerm;

    @BeforeEach
    void setUp() {
        permissionService.evictAllCache();

        adminPerm = new UserPermission();
        adminPerm.setUserId(1L);
        adminPerm.setRole(UserRole.ADMIN);
        adminPerm.setMaxLevel(PermissionLevel.RESTRICTED);

        viewerPerm = new UserPermission();
        viewerPerm.setUserId(2L);
        viewerPerm.setRole(UserRole.VIEWER);
        viewerPerm.setMaxLevel(PermissionLevel.INTERNAL);
    }

    @Test
    @DisplayName("管理员拥有所有操作权限")
    void adminHasAllPermissions() {
        when(permissionMapper.selectOne(any())).thenReturn(adminPerm);

        assertTrue(permissionService.hasPermission(1L, OperationType.VIEW));
        assertTrue(permissionService.hasPermission(1L, OperationType.CREATE));
        assertTrue(permissionService.hasPermission(1L, OperationType.DELETE));
        assertTrue(permissionService.hasPermission(1L, OperationType.MANAGE_PERMISSION));
    }

    @Test
    @DisplayName("只读用户只能查看")
    void viewerCanOnlyView() {
        when(permissionMapper.selectOne(any())).thenReturn(viewerPerm);

        assertTrue(permissionService.hasPermission(2L, OperationType.VIEW));
        assertFalse(permissionService.hasPermission(2L, OperationType.CREATE));
        assertFalse(permissionService.hasPermission(2L, OperationType.DELETE));
    }

    @Test
    @DisplayName("无权限时checkPermission抛出异常")
    void checkPermissionThrowsOnDenied() {
        when(permissionMapper.selectOne(any())).thenReturn(viewerPerm);

        assertThrows(BizException.class, () ->
                permissionService.checkPermission(2L, OperationType.DELETE));
    }

    @Test
    @DisplayName("用户不存在时返回PUBLIC级别")
    void unknownUserGetsPublicLevel() {
        when(permissionMapper.selectOne(any())).thenReturn(null);

        assertEquals(PermissionLevel.PUBLIC, permissionService.getMaxLevel(99L));
    }

    @Test
    @DisplayName("构建向量过滤条件")
    void buildVectorFilter() {
        when(permissionMapper.selectOne(any())).thenReturn(adminPerm);

        Map<String, Object> filter = permissionService.buildVectorFilter(1L);
        assertEquals(3, filter.get("max_permission_level"));
    }

    @Test
    @DisplayName("权限缓存生效")
    void cacheWorks() {
        when(permissionMapper.selectOne(any())).thenReturn(adminPerm);

        // 第一次调用
        permissionService.getUserPermission(1L);
        // 第二次调用应该走缓存
        permissionService.getUserPermission(1L);

        // selectOne 只应被调用一次
        org.mockito.Mockito.verify(permissionMapper, org.mockito.Mockito.times(1)).selectOne(any());
    }

    @Test
    @DisplayName("解析允许的分类列表")
    void parseAllowedCategories() {
        adminPerm.setAllowedCategories("[1,2,3]");
        when(permissionMapper.selectOne(any())).thenReturn(adminPerm);

        List<Long> categories = permissionService.getAllowedCategories(1L);
        assertEquals(List.of(1L, 2L, 3L), categories);
    }

    @Test
    @DisplayName("分类为null时返回null表示不限制")
    void nullCategoriesMeansNoRestriction() {
        adminPerm.setAllowedCategories(null);
        when(permissionMapper.selectOne(any())).thenReturn(adminPerm);

        assertNull(permissionService.getAllowedCategories(1L));
    }
}
