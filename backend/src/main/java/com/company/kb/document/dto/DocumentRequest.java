package com.company.kb.document.dto;

import com.company.kb.common.enums.PermissionLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 文档创建/更新请求
 */
@Data
public class DocumentRequest {

    @NotBlank(message = "标题不能为空")
    private String title;

    @NotBlank(message = "内容不能为空")
    private String content;

    private String summary;

    @NotNull(message = "分类不能为空")
    private Long categoryId;

    private PermissionLevel permissionLevel = PermissionLevel.INTERNAL;

    private List<String> tags;
}
