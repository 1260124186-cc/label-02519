package com.company.kb.category.controller;

import com.company.kb.category.entity.Category;
import com.company.kb.category.service.CategoryService;
import com.company.kb.common.exception.BizException;
import com.company.kb.common.exception.GlobalExceptionHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.filter.CharacterEncodingFilter;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryController MockMvc 测试")
class CategoryControllerTest {

    @Mock private CategoryService categoryService;
    @InjectMocks private CategoryController categoryController;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        CharacterEncodingFilter encodingFilter = new CharacterEncodingFilter("UTF-8", true);
        mockMvc = MockMvcBuilders.standaloneSetup(categoryController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .addFilters(encodingFilter)
                .build();
    }

    @Nested
    @DisplayName("POST /categories - 创建分类")
    class CreateCategoryTests {

        @Test
        @DisplayName("创建顶级分类成功")
        void createTopLevelCategory() throws Exception {
            when(categoryService.create(any(Category.class))).thenReturn(1L);

            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"技术文档","parentId":0}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").value(1));
        }

        @Test
        @DisplayName("创建子分类成功")
        void createChildCategory() throws Exception {
            when(categoryService.create(any(Category.class))).thenReturn(2L);

            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"Spring Boot","parentId":1}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").value(2));

            verify(categoryService).create(argThat(cat -> cat.getParentId() == 1L));
        }

        @Test
        @DisplayName("创建分类-名称为空返回400")
        void createCategoryEmptyName() throws Exception {
            when(categoryService.create(any(Category.class)))
                    .thenThrow(new BizException(400, "分类名称不能为空"));

            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"","parentId":0}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));
        }

        @Test
        @DisplayName("创建分类-父分类不存在返回404")
        void createCategoryParentNotFound() throws Exception {
            when(categoryService.create(any(Category.class)))
                    .thenThrow(new BizException(404, "父分类不存在"));

            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"子分类","parentId":999}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(404));
        }
    }

    @Nested
    @DisplayName("PUT /categories - 更新分类")
    class UpdateCategoryTests {

        @Test
        @DisplayName("更新分类名称成功")
        void updateCategoryName() throws Exception {
            doNothing().when(categoryService).update(any(Category.class));

            mockMvc.perform(put("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"id":1,"name":"新名称"}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(categoryService).update(argThat(cat -> "新名称".equals(cat.getName())));
        }

        @Test
        @DisplayName("更新不存在的分类返回404")
        void updateNonExistentCategory() throws Exception {
            doThrow(new BizException(404, "分类不存在"))
                    .when(categoryService).update(any(Category.class));

            mockMvc.perform(put("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"id":999,"name":"新名称"}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(404));
        }

        @Test
        @DisplayName("更新分类-移动到新父分类")
        void updateCategoryParent() throws Exception {
            doNothing().when(categoryService).update(any(Category.class));

            mockMvc.perform(put("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"id":2,"name":"子分类","parentId":3}
                                    """))
                    .andExpect(status().isOk());

            verify(categoryService).update(argThat(cat -> cat.getParentId() == 3L));
        }
    }

    @Nested
    @DisplayName("DELETE /categories/{id} - 删除分类")
    class DeleteCategoryTests {

        @Test
        @DisplayName("删除空分类成功")
        void deleteEmptyCategory() throws Exception {
            doNothing().when(categoryService).delete(1L);

            mockMvc.perform(delete("/categories/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(categoryService).delete(1L);
        }

        @Test
        @DisplayName("删除有子分类的分类返回400")
        void deleteCategoryWithChildren() throws Exception {
            doThrow(new BizException(400, "存在子分类，无法删除"))
                    .when(categoryService).delete(1L);

            mockMvc.perform(delete("/categories/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("存在子分类，无法删除"));
        }

        @Test
        @DisplayName("删除不存在的分类返回404")
        void deleteNonExistentCategory() throws Exception {
            doThrow(new BizException(404, "分类不存在"))
                    .when(categoryService).delete(999L);

            mockMvc.perform(delete("/categories/999"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(404));
        }

        @Test
        @DisplayName("删除有关联文档的分类返回400")
        void deleteCategoryWithDocuments() throws Exception {
            doThrow(new BizException(400, "分类下存在文档，无法删除"))
                    .when(categoryService).delete(1L);

            mockMvc.perform(delete("/categories/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));
        }
    }

    @Nested
    @DisplayName("GET /categories/tree - 分类树")
    class TreeTests {

        @Test
        @DisplayName("获取分类树成功")
        void getTreeSuccess() throws Exception {
            Category top1 = new Category();
            top1.setId(1L);
            top1.setName("技术文档");
            top1.setParentId(0L);

            Category top2 = new Category();
            top2.setId(2L);
            top2.setName("产品文档");
            top2.setParentId(0L);

            when(categoryService.listTree()).thenReturn(List.of(top1, top2));

            mockMvc.perform(get("/categories/tree"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data.length()").value(2))
                    .andExpect(jsonPath("$.data[0].name").value("技术文档"));
        }

        @Test
        @DisplayName("空分类树返回空数组")
        void getEmptyTree() throws Exception {
            when(categoryService.listTree()).thenReturn(List.of());

            mockMvc.perform(get("/categories/tree"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isEmpty());
        }
    }

    @Nested
    @DisplayName("GET /categories - 全部分类列表")
    class ListAllTests {

        @Test
        @DisplayName("获取全部分类成功")
        void listAllSuccess() throws Exception {
            Category cat1 = new Category();
            cat1.setId(1L);
            cat1.setName("技术文档");
            cat1.setParentId(0L);

            Category cat2 = new Category();
            cat2.setId(2L);
            cat2.setName("Spring Boot");
            cat2.setParentId(1L);

            when(categoryService.listAll()).thenReturn(List.of(cat1, cat2));

            mockMvc.perform(get("/categories"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(2));
        }

        @Test
        @DisplayName("无分类时返回空列表")
        void listAllEmpty() throws Exception {
            when(categoryService.listAll()).thenReturn(List.of());

            mockMvc.perform(get("/categories"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isEmpty());
        }
    }

    @Nested
    @DisplayName("边界情况测试")
    class EdgeCaseTests {

        @Test
        @DisplayName("分类名称包含特殊字符")
        void categoryNameWithSpecialChars() throws Exception {
            when(categoryService.create(any(Category.class))).thenReturn(1L);

            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"技术/开发 (2024)","parentId":0}
                                    """))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("分类名称超长")
        void categoryNameTooLong() throws Exception {
            String longName = "a".repeat(256);
            when(categoryService.create(any(Category.class)))
                    .thenThrow(new BizException(400, "分类名称过长"));

            mockMvc.perform(post("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"" + longName + "\",\"parentId\":0}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));
        }

        @Test
        @DisplayName("删除ID为0的分类")
        void deleteZeroId() throws Exception {
            doThrow(new BizException(400, "无效的分类ID"))
                    .when(categoryService).delete(0L);

            mockMvc.perform(delete("/categories/0"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));
        }

        @Test
        @DisplayName("分类循环引用检测")
        void circularReferenceDetection() throws Exception {
            doThrow(new BizException(400, "不能将分类移动到其子分类下"))
                    .when(categoryService).update(any(Category.class));

            mockMvc.perform(put("/categories")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"id":1,"parentId":2}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));
        }
    }
}
