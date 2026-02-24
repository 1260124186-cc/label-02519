package com.company.kb.document.dto;

import com.company.kb.common.enums.PermissionLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 文档创建/更新请求
 */
@Data
@Schema(description = "文档创建/更新请求")
public class DocumentRequest {

    @NotBlank(message = "标题不能为空")
    @Schema(description = "文档标题", example = "Spring Boot 部署指南", requiredMode = Schema.RequiredMode.REQUIRED)
    private String title;

    @NotBlank(message = "内容不能为空")
    @Schema(description = "文档内容（支持 Markdown）", example = "## 部署步骤\n1. 打包\n2. 上传\n3. 启动", requiredMode = Schema.RequiredMode.REQUIRED)
    private String content;

    @Schema(description = "文档摘要", example = "Spring Boot 应用部署流程")
    private String summary;

    @NotNull(message = "分类不能为空")
    @Schema(description = "所属分类ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long categoryId;

    @Schema(description = "权限级别：PUBLIC/INTERNAL/CONFIDENTIAL/RESTRICTED", defaultValue = "INTERNAL")
    private PermissionLevel permissionLevel = PermissionLevel.INTERNAL;

    @Schema(description = "标签列表", example = "[\"spring-boot\",\"部署\"]")
    private List<String> tags;
}
