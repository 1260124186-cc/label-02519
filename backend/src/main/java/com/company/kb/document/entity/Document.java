package com.company.kb.document.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.company.kb.common.enums.DocStatus;
import com.company.kb.common.enums.PermissionLevel;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 知识文档实体
 */
@Data
@TableName("kb_document")
public class Document {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 文档标题 */
    private String title;

    /** 文档内容（Markdown） */
    private String content;

    /** 摘要 */
    private String summary;

    /** 所属分类 ID */
    private Long categoryId;

    /** 文档状态 */
    private DocStatus status;

    /** 权限级别 */
    private PermissionLevel permissionLevel;

    /** 标签（JSON 数组） */
    private String tags;

    /** 创建人 ID */
    private Long creatorId;

    /** 最后修改人 ID */
    private Long updaterId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
