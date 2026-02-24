package com.company.kb.ai.provider.milvus;

import com.company.kb.ai.spi.VectorStore;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Milvus 向量数据库配置
 * <p>
 * 通过 application.yml 配置 kb.vector.milvus.* 启用。
 *
 * <pre>
 * kb.vector:
 *   store-type: milvus
 *   collection-name: kb_documents
 *   milvus:
 *     host: localhost
 *     port: 19530
 * </pre>
 */
@Slf4j
@Configuration
@ConfigurationProperties(prefix = "kb.vector.milvus")
@Data
public class MilvusProviderConfig {

    private String host = "localhost";
    private int port = 19530;

    @Bean
    @ConditionalOnProperty(name = "kb.vector.store-type", havingValue = "milvus")
    public VectorStore milvusVectorStore() {
        log.info("注册 Milvus 向量存储, host={}, port={}", host, port);
        MilvusVectorStore store = new MilvusVectorStore(host, port, "kb_documents");
        store.init();
        return store;
    }
}
