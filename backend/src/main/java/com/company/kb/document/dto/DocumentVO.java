package com.company.kb.document.dto;

import com.company.kb.common.enums.DocStatus;
import com.company.kb.common.enums.PermissionLevel;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 文档响应 DTO
 */
@Data
public class DocumentVO {
    private Long id;
    private String title;
    private String content;
    private String summary;
    private Long categoryId;
    private String categoryName;
    private DocStatus status;
    private PermissionLevel permissionLevel;
    private List<String> tags;
    private Long creatorId;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
