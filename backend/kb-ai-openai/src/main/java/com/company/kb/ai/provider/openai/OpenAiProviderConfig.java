package com.company.kb.ai.provider.openai;

import com.company.kb.ai.spi.EmbeddingService;
import com.company.kb.ai.spi.LlmService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAI 兼容 API 配置
 * <p>
 * 支持 OpenAI / Azure OpenAI / 任何兼容 OpenAI API 的服务（如 vLLM 等）。
 * 通过 application.yml 配置 kb.ai.openai.* 启用。
 */
@Slf4j
@Configuration
@ConfigurationProperties(prefix = "kb.ai.openai")
@Data
public class OpenAiProviderConfig {

    private String baseUrl = "https://api.openai.com/v1";
    private String apiKey = "";
    private String embeddingModel = "text-embedding-3-small";
    private String chatModel = "gpt-4o-mini";
    private int timeoutSeconds = 30;
    private int maxTokens = 2048;
    private double temperature = 0.3;
    private int embeddingDimension = 1536;

    @Bean
    @ConditionalOnProperty(name = "kb.ai.embedding-provider", havingValue = "openai")
    public EmbeddingService openAiEmbeddingService() {
        log.info("注册 OpenAI Embedding 服务, model={}, baseUrl={}", embeddingModel, baseUrl);
        return new OpenAiEmbeddingService(baseUrl, apiKey, embeddingModel, timeoutSeconds, embeddingDimension);
    }

    @Bean
    @ConditionalOnProperty(name = "kb.ai.llm-provider", havingValue = "openai")
    public LlmService openAiLlmService() {
        log.info("注册 OpenAI LLM 服务, model={}, baseUrl={}", chatModel, baseUrl);
        return new OpenAiLlmService(baseUrl, apiKey, chatModel, timeoutSeconds, maxTokens, temperature);
    }
}
