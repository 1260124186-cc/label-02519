package com.company.kb.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import lombok.Getter;

/**
 * 文档状态
 */
@Getter
public enum DocStatus {

    DRAFT(0, "草稿"),
    PUBLISHED(1, "已发布"),
    ARCHIVED(2, "已归档"),
    INDEXING(3, "索引中"),
    INDEX_FAILED(4, "索引失败");

    @EnumValue
    private final int code;
    private final String desc;

    DocStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
