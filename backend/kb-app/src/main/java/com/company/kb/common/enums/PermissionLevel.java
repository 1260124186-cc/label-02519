package com.company.kb.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import lombok.Getter;

/**
 * 文档权限级别
 */
@Getter
public enum PermissionLevel {

    PUBLIC(0, "公开"),
    INTERNAL(1, "内部"),
    CONFIDENTIAL(2, "机密"),
    RESTRICTED(3, "绝密");

    @EnumValue
    private final int code;
    private final String desc;

    PermissionLevel(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static PermissionLevel fromCode(int code) {
        for (PermissionLevel level : values()) {
            if (level.code == code) return level;
        }
        throw new IllegalArgumentException("未知权限级别: " + code);
    }
}
