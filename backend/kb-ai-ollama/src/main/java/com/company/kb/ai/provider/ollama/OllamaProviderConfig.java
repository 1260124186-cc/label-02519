package com.company.kb.ai.provider.ollama;

import com.company.kb.ai.spi.EmbeddingService;
import com.company.kb.ai.spi.LlmService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Ollama 本地模型配置
 * <p>
 * 通过 application.yml 配置 kb.ai.ollama.* 启用。
 * 适用于私有化部署，无需外部 API Key。
 *
 * <pre>
 * kb.ai:
 *   embedding-provider: ollama
 *   llm-provider: ollama
 *   ollama:
 *     base-url: http://localhost:11434
 *     embedding-model: nomic-embed-text
 *     chat-model: qwen2:7b
 * </pre>
 */
@Slf4j
@Configuration
@ConfigurationProperties(prefix = "kb.ai.ollama")
@Data
public class OllamaProviderConfig {

    private String baseUrl = "http://localhost:11434";
    private String embeddingModel = "nomic-embed-text";
    private String chatModel = "qwen2:7b";
    private int timeoutSeconds = 60;
    private int embeddingDimension = 768;

    @Bean
    @ConditionalOnProperty(name = "kb.ai.embedding-provider", havingValue = "ollama")
    public EmbeddingService ollamaEmbeddingService() {
        log.info("注册 Ollama Embedding 服务, model={}, baseUrl={}", embeddingModel, baseUrl);
        return new OllamaEmbeddingService(baseUrl, embeddingModel, timeoutSeconds, embeddingDimension);
    }

    @Bean
    @ConditionalOnProperty(name = "kb.ai.llm-provider", havingValue = "ollama")
    public LlmService ollamaLlmService() {
        log.info("注册 Ollama LLM 服务, model={}, baseUrl={}", chatModel, baseUrl);
        return new OllamaLlmService(baseUrl, chatModel, timeoutSeconds);
    }
}
