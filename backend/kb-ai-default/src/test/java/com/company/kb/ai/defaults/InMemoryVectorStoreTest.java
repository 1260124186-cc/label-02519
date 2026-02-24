package com.company.kb.ai.defaults;

import com.company.kb.ai.spi.VectorSearchResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("InMemoryVectorStore 单元测试")
class InMemoryVectorStoreTest {

    private InMemoryVectorStore store;

    @BeforeEach
    void setUp() {
        store = new InMemoryVectorStore();
    }

    @Test
    @DisplayName("存储和检索向量")
    void upsertAndSearch() {
        float[] vec = {1.0f, 0.0f, 0.0f};
        Map<String, Object> meta = Map.of("document_id", 1L, "content", "test content",
                "permission_level", 0, "category_id", 1L);
        store.upsert("1_0", vec, meta);

        List<VectorSearchResult> results = store.search(vec, 5, 0.5, null);
        assertEquals(1, results.size());
        assertEquals("test content", results.get(0).getContent());
    }

    @Test
    @DisplayName("权限过滤生效")
    void searchWithPermissionFilter() {
        float[] vec = {1.0f, 0.0f, 0.0f};
        store.upsert("1_0", vec, Map.of("document_id", 1L, "content", "public",
                "permission_level", 0, "category_id", 1L));
        store.upsert("2_0", vec, Map.of("document_id", 2L, "content", "secret",
                "permission_level", 3, "category_id", 1L));

        // 只能看到 permission_level <= 1 的
        Map<String, Object> filter = Map.of("max_permission_level", 1);
        List<VectorSearchResult> results = store.search(vec, 10, 0.0, filter);
        assertEquals(1, results.size());
        assertEquals("public", results.get(0).getContent());
    }

    @Test
    @DisplayName("按文档ID删除")
    void deleteByDocumentId() {
        float[] vec = {1.0f, 0.0f, 0.0f};
        store.upsert("1_0", vec, Map.of("document_id", 1L, "content", "c1",
                "permission_level", 0, "category_id", 1L));
        store.upsert("1_1", vec, Map.of("document_id", 1L, "content", "c2",
                "permission_level", 0, "category_id", 1L));
        store.upsert("2_0", vec, Map.of("document_id", 2L, "content", "c3",
                "permission_level", 0, "category_id", 1L));

        store.deleteByDocumentId(1L);

        List<VectorSearchResult> results = store.search(vec, 10, 0.0, null);
        assertEquals(1, results.size());
        assertEquals("c3", results.get(0).getContent());
    }

    @Test
    @DisplayName("批量存储")
    void upsertBatch() {
        float[] v1 = {1.0f, 0.0f};
        float[] v2 = {0.0f, 1.0f};
        Map<String, Object> m1 = Map.of("document_id", 1L, "content", "a",
                "permission_level", 0, "category_id", 1L);
        Map<String, Object> m2 = Map.of("document_id", 2L, "content", "b",
                "permission_level", 0, "category_id", 1L);

        store.upsertBatch(List.of("1_0", "2_0"), List.of(v1, v2), List.of(m1, m2));

        List<VectorSearchResult> results = store.search(v1, 10, 0.0, null);
        assertEquals(2, results.size());
    }

    @Test
    @DisplayName("分类过滤生效")
    void searchWithCategoryFilter() {
        float[] vec = {1.0f, 0.0f, 0.0f};
        store.upsert("1_0", vec, Map.of("document_id", 1L, "content", "cat1",
                "permission_level", 0, "category_id", 1L));
        store.upsert("2_0", vec, Map.of("document_id", 2L, "content", "cat2",
                "permission_level", 0, "category_id", 2L));

        Map<String, Object> filter = Map.of("max_permission_level", 3, "category_ids", List.of(1L));
        List<VectorSearchResult> results = store.search(vec, 10, 0.0, filter);
        assertEquals(1, results.size());
        assertEquals("cat1", results.get(0).getContent());
    }
}
