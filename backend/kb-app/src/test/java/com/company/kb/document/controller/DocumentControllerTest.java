package com.company.kb.document.controller;

import com.company.kb.common.exception.BizException;
import com.company.kb.common.exception.GlobalExceptionHandler;
import com.company.kb.document.dto.DocumentVO;
import com.company.kb.document.service.DocumentService;
import com.company.kb.permission.enums.OperationType;
import com.company.kb.permission.service.PermissionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.filter.CharacterEncodingFilter;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DocumentController MockMvc 测试")
class DocumentControllerTest {

    @Mock private DocumentService documentService;
    @Mock private PermissionService permissionService;
    @InjectMocks private DocumentController documentController;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        CharacterEncodingFilter encodingFilter = new CharacterEncodingFilter("UTF-8", true);
        mockMvc = MockMvcBuilders.standaloneSetup(documentController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .addFilters(encodingFilter)
                .build();
    }

    @Test
    @DisplayName("POST /documents - 创建文档成功")
    void createDocument() throws Exception {
        when(documentService.createDocument(any(), eq(1L))).thenReturn(100L);

        mockMvc.perform(post("/documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", "1")
                        .content("""
                                {"title":"测试","content":"内容","categoryId":1,"permissionLevel":"INTERNAL"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value(100));
    }

    @Test
    @DisplayName("POST /documents - 缺少X-User-Id返回400")
    void createDocumentMissingHeader() throws Exception {
        mockMvc.perform(post("/documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"测试","content":"内容","categoryId":1}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /documents/{id} - 文档详情")
    void getDocumentDetail() throws Exception {
        DocumentVO vo = new DocumentVO();
        vo.setId(1L);
        vo.setTitle("测试文档");
        when(documentService.getDetail(1L, 1L)).thenReturn(vo);

        mockMvc.perform(get("/documents/1")
                        .header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("测试文档"));
    }

    @Test
    @DisplayName("GET /documents/{id} - 文档不存在返回404")
    void getDocumentNotFound() throws Exception {
        when(documentService.getDetail(999L, 1L)).thenThrow(new BizException(404, "文档不存在"));

        mockMvc.perform(get("/documents/999")
                        .header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    @DisplayName("DELETE /documents/{id} - 权限不足返回403")
    void deleteDocumentForbidden() throws Exception {
        doThrow(new BizException(403, "无权执行此操作: DELETE"))
                .when(permissionService).checkPermission(2L, OperationType.DELETE);

        mockMvc.perform(delete("/documents/1")
                        .header("X-User-Id", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("无权执行此操作: DELETE"));
    }

    @Test
    @DisplayName("DELETE /documents/{id} - 管理员删除成功")
    void deleteDocumentSuccess() throws Exception {
        doNothing().when(permissionService).checkPermission(1L, OperationType.DELETE);

        mockMvc.perform(delete("/documents/1")
                        .header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("POST /documents/{id}/publish - 发布成功")
    void publishDocument() throws Exception {
        mockMvc.perform(post("/documents/1/publish")
                        .header("X-User-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(documentService).publishAndIndex(1L, 1L);
    }
}
