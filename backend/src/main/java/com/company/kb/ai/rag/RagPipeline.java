package com.company.kb.ai.rag;

import com.company.kb.ai.spi.EmbeddingService;
import com.company.kb.ai.spi.LlmService;
import com.company.kb.ai.spi.VectorSearchResult;
import com.company.kb.ai.spi.VectorStore;
import com.company.kb.permission.service.PermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * RAG（检索增强生成）标准流程编排器
 * <p>
 * 流程：Query → Embedding → 向量检索（权限前置过滤）→ 上下文组装 → LLM 生成
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RagPipeline {

    private final EmbeddingService embeddingService;
    private final VectorStore vectorStore;
    private final LlmService llmService;
    private final PermissionService permissionService;

    @Value("${kb.rag.top-k:5}")
    private int topK;

    @Value("${kb.rag.score-threshold:0.7}")
    private double scoreThreshold;

    private static final String SYSTEM_PROMPT = """
            你是一个企业内部知识库助手。请根据以下检索到的文档片段回答用户问题。
            
            规则：
            1. 只基于提供的上下文回答，不要编造信息
            2. 如果上下文中没有相关信息，请明确告知用户
            3. 回答要准确、简洁、专业
            4. 如果涉及多个文档，请综合回答并标注来源
            """;

    /**
     * 执行完整 RAG 流程
     *
     * @param question 用户问题
     * @param userId   当前用户 ID（用于权限过滤）
     * @return RAG 结果
     */
    public RagResult execute(String question, Long userId) {
        log.info("RAG 流程开始, userId={}, question={}", userId, question);

        // Step 1: Query Embedding
        float[] queryVector = embeddingService.embed(question);

        // Step 2: 构建权限过滤条件（权限前置）
        Map<String, Object> permissionFilter = permissionService.buildVectorFilter(userId);

        // Step 3: 向量检索（带权限过滤）
        List<VectorSearchResult> searchResults =
                vectorStore.search(queryVector, topK, scoreThreshold, permissionFilter);

        if (searchResults.isEmpty()) {
            log.info("RAG 检索无结果, userId={}", userId);
            return RagResult.builder()
                    .answer("未找到与您问题相关的文档内容。请尝试换个方式提问，或确认相关文档已发布。")
                    .sources(List.of())
                    .build();
        }

        // Step 4: 上下文组装
        List<String> contexts = searchResults.stream()
                .map(VectorSearchResult::getContent)
                .collect(Collectors.toList());

        // Step 5: LLM 生成
        String answer = llmService.chatWithContext(SYSTEM_PROMPT, contexts, question);

        // 构建来源信息
        List<RagResult.Source> sources = searchResults.stream()
                .map(r -> RagResult.Source.builder()
                        .documentId(toLong(r.getMetadata().get("document_id")))
                        .chunkIndex(toInt(r.getMetadata().get("chunk_index")))
                        .score(r.getScore())
                        .snippet(truncate(r.getContent(), 200))
                        .build())
                .collect(Collectors.toList());

        log.info("RAG 流程完成, userId={}, sources={}", userId, sources.size());

        return RagResult.builder()
                .answer(answer)
                .sources(sources)
                .build();
    }

    /**
     * 仅检索，不生成（用于调试或纯搜索场景）
     */
    public List<VectorSearchResult> searchOnly(String question, Long userId) {
        float[] queryVector = embeddingService.embed(question);
        Map<String, Object> filter = permissionService.buildVectorFilter(userId);
        return vectorStore.search(queryVector, topK, scoreThreshold, filter);
    }

    private Long toLong(Object obj) {
        if (obj instanceof Number) return ((Number) obj).longValue();
        return obj != null ? Long.parseLong(obj.toString()) : null;
    }

    private int toInt(Object obj) {
        if (obj instanceof Number) return ((Number) obj).intValue();
        return obj != null ? Integer.parseInt(obj.toString()) : 0;
    }

    private String truncate(String text, int maxLen) {
        if (text == null) return "";
        return text.length() > maxLen ? text.substring(0, maxLen) + "..." : text;
    }
}
