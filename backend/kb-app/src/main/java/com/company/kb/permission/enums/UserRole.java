package com.company.kb.permission.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import lombok.Getter;

/**
 * 用户角色枚举
 */
@Getter
public enum UserRole {

    VIEWER(0, "只读用户", "仅可查看文档"),
    EDITOR(1, "编辑者", "可创建和编辑文档"),
    ADMIN(2, "管理员", "拥有全部权限");

    @EnumValue
    private final int code;
    private final String name;
    private final String desc;

    UserRole(int code, String name, String desc) {
        this.code = code;
        this.name = name;
        this.desc = desc;
    }

    public static UserRole fromCode(int code) {
        for (UserRole role : values()) {
            if (role.code == code) return role;
        }
        throw new IllegalArgumentException("未知角色: " + code);
    }
}
