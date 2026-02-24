package com.company.kb.permission.enums;

/**
 * 操作类型枚举
 * 用于细粒度的操作级权限控制
 */
public enum OperationType {

    /** 查看文档 */
    VIEW,
    /** 创建文档 */
    CREATE,
    /** 编辑文档 */
    EDIT,
    /** 删除文档 */
    DELETE,
    /** 发布文档 */
    PUBLISH,
    /** 管理分类 */
    MANAGE_CATEGORY,
    /** 管理用户权限 */
    MANAGE_PERMISSION
}
