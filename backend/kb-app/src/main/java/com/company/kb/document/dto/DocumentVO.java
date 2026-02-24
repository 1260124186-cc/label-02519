package com.company.kb.document.dto;

import com.company.kb.common.enums.DocStatus;
import com.company.kb.common.enums.PermissionLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 文档响应 DTO
 */
@Data
@Schema(description = "文档详情响应")
public class DocumentVO {

    @Schema(description = "文档ID", example = "1234567890")
    private Long id;

    @Schema(description = "文档标题", example = "Spring Boot 部署指南")
    private String title;

    @Schema(description = "文档内容（Markdown）", example = "## 部署步骤\n1. 打包...")
    private String content;

    @Schema(description = "文档摘要", example = "Spring Boot 应用部署流程")
    private String summary;

    @Schema(description = "所属分类ID", example = "1")
    private Long categoryId;

    @Schema(description = "分类名称", example = "技术文档")
    private String categoryName;

    @Schema(description = "文档状态：DRAFT/PUBLISHED/ARCHIVED/INDEXING/INDEX_FAILED")
    private DocStatus status;

    @Schema(description = "权限级别：PUBLIC/INTERNAL/CONFIDENTIAL/RESTRICTED")
    private PermissionLevel permissionLevel;

    @Schema(description = "标签列表", example = "[\"spring-boot\",\"部署\"]")
    private List<String> tags;

    @Schema(description = "创建人ID", example = "1")
    private Long creatorId;

    @Schema(description = "创建时间", example = "2026-02-24 10:00:00")
    private LocalDateTime createTime;

    @Schema(description = "更新时间", example = "2026-02-24 10:30:00")
    private LocalDateTime updateTime;
}
