package com.company.kb.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI / Swagger 文档配置
 * <p>
 * 访问地址：http://localhost:8080/api/swagger-ui.html
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI knowledgeBaseOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("企业内部知识库系统 API")
                        .description("""
                                企业内部知识库系统 RESTful API 文档。
                                
                                ## 功能模块
                                - **文档管理**：文档 CRUD、发布、向量索引
                                - **分类管理**：树形分类结构管理
                                - **知识检索**：纯向量检索 + RAG 检索增强生成
                                - **权限控制**：RBAC 角色权限 + 文档级权限过滤
                                
                                ## 认证方式
                                通过请求头 `X-User-Id` 传递用户身份。
                                
                                ## 错误码说明
                                | 错误码 | 说明 |
                                |--------|------|
                                | 200 | 成功 |
                                | 400 | 参数错误（缺少必填字段、格式不正确） |
                                | 403 | 无权限（角色权限不足或文档权限级别不够） |
                                | 404 | 资源不存在 |
                                | 429 | 请求过于频繁（触发限流） |
                                | 500 | 系统内部错误 |
                                
                                ## 测试账号
                                | userId | 角色 | 权限级别 |
                                |--------|------|----------|
                                | 1 | ADMIN | RESTRICTED（绝密） |
                                | 2 | EDITOR | INTERNAL（内部） |
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Knowledge Base Team")
                                .email("kb-team@company.com")))
                .components(new Components()
                        .addResponses("BadRequest", new ApiResponse()
                                .description("参数错误")
                                .content(new Content().addMediaType("application/json",
                                        new MediaType().example("{\"code\":400,\"message\":\"标题不能为空\"}"))))
                        .addResponses("Forbidden", new ApiResponse()
                                .description("无权限")
                                .content(new Content().addMediaType("application/json",
                                        new MediaType().example("{\"code\":403,\"message\":\"无权执行此操作: DELETE\"}"))))
                        .addResponses("NotFound", new ApiResponse()
                                .description("资源不存在")
                                .content(new Content().addMediaType("application/json",
                                        new MediaType().example("{\"code\":404,\"message\":\"文档不存在\"}"))))
                        .addResponses("TooManyRequests", new ApiResponse()
                                .description("请求过于频繁")
                                .content(new Content().addMediaType("application/json",
                                        new MediaType().example("{\"code\":429,\"message\":\"请求过于频繁，请稍后再试\"}"))))
                        .addResponses("InternalError", new ApiResponse()
                                .description("系统内部错误")
                                .content(new Content().addMediaType("application/json",
                                        new MediaType().example("{\"code\":500,\"message\":\"系统内部错误\"}")))));
    }

    /**
     * 全局添加 X-User-Id 请求头参数说明
     */
    @Bean
    public OperationCustomizer globalHeaderCustomizer() {
        return (operation, handlerMethod) -> {
            Parameter userIdHeader = new Parameter()
                    .in("header")
                    .name("X-User-Id")
                    .description("用户ID（必填，用于权限校验）")
                    .required(true)
                    .schema(new StringSchema().example("1"));
            boolean hasHeader = operation.getParameters() != null &&
                    operation.getParameters().stream()
                            .anyMatch(p -> "X-User-Id".equals(p.getName()));
            if (!hasHeader && handlerMethod.getMethodParameters() != null) {
                boolean needsHeader = java.util.Arrays.stream(handlerMethod.getMethodParameters())
                        .anyMatch(p -> p.hasParameterAnnotation(
                                org.springframework.web.bind.annotation.RequestHeader.class));
                if (needsHeader) {
                    operation.addParametersItem(userIdHeader);
                }
            }
            return operation;
        };
    }
}
