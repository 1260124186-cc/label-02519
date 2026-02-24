package com.company.kb.permission.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.company.kb.common.enums.PermissionLevel;
import com.company.kb.permission.enums.UserRole;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户权限实体
 * 记录用户角色、可访问的最高权限级别和分类范围
 */
@Data
@TableName("kb_user_permission")
public class UserPermission {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 用户 ID */
    private Long userId;

    /** 用户角色 */
    private UserRole role;

    /** 用户可访问的最高权限级别 */
    private PermissionLevel maxLevel;

    /** 允许访问的分类 ID 列表（JSON 数组，null 表示全部） */
    private String allowedCategories;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
