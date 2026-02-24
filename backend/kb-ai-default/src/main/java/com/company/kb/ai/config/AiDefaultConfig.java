package com.company.kb.ai.config;

import com.company.kb.ai.defaults.*;
import com.company.kb.ai.spi.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI 组件默认实现配置
 * <p>
 * 仅在没有其他实现 Bean 时注册默认实现。
 * 生产环境通过配置切换为真实实现（OpenAI / Ollama / Milvus 等）。
 */
@Slf4j
@Configuration
public class AiDefaultConfig {

    @Bean
    @ConditionalOnMissingBean(DocumentChunker.class)
    @ConditionalOnProperty(name = "kb.ai.chunker-type", havingValue = "fixed", matchIfMissing = true)
    public DocumentChunker defaultDocumentChunker() {
        log.info("注册默认文档分块器（固定长度）");
        return new DefaultDocumentChunker();
    }

    @Bean
    @ConditionalOnMissingBean(DocumentChunker.class)
    @ConditionalOnProperty(name = "kb.ai.chunker-type", havingValue = "semantic")
    public DocumentChunker semanticDocumentChunker() {
        log.info("注册语义文档分块器（按段落/标题边界）");
        return new SemanticDocumentChunker();
    }

    @Bean
    @ConditionalOnMissingBean(EmbeddingService.class)
    @ConditionalOnProperty(name = "kb.ai.embedding-provider", havingValue = "local", matchIfMissing = true)
    public EmbeddingService defaultEmbeddingService() {
        log.warn("注册默认 Embedding 服务（伪向量），仅用于开发测试");
        return new DefaultEmbeddingService();
    }

    @Bean
    @ConditionalOnMissingBean(LlmService.class)
    @ConditionalOnProperty(name = "kb.ai.llm-provider", havingValue = "local", matchIfMissing = true)
    public LlmService defaultLlmService() {
        log.warn("注册默认 LLM 服务（回显模式），仅用于开发测试");
        return new DefaultLlmService();
    }

    @Bean
    @ConditionalOnMissingBean(VectorStore.class)
    @ConditionalOnProperty(name = "kb.vector.store-type", havingValue = "memory", matchIfMissing = true)
    public VectorStore defaultVectorStore() {
        log.warn("注册内存向量存储，仅用于开发测试");
        return new InMemoryVectorStore();
    }

    @Bean
    @ConditionalOnMissingBean(ResultReranker.class)
    public ResultReranker defaultResultReranker() {
        log.info("注册默认重排序器（关键词+向量混合排序）");
        return new DefaultResultReranker();
    }
}
