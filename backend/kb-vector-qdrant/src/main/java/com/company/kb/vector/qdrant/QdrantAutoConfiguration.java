package com.company.kb.vector.qdrant;

import com.company.kb.ai.spi.VectorStore;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Qdrant 向量数据库自动配置
 * <p>
 * 当满足以下条件时自动配置：
 * 1. 类路径中存在 QdrantVectorStore
 * 2. 配置 kb.vector.provider=qdrant
 * 3. 没有其他 VectorStore Bean
 * <p>
 * 配置示例：
 * <pre>
 * kb:
 *   vector:
 *     provider: qdrant
 *     qdrant:
 *       host: localhost
 *       port: 6333
 *       collection: kb_vectors
 *       dimension: 1536
 *       api-key: your-api-key  # 可选
 *       timeout: 30
 * </pre>
 */
@AutoConfiguration
@ConditionalOnClass(QdrantVectorStore.class)
@ConditionalOnProperty(name = "kb.vector.provider", havingValue = "qdrant")
@EnableConfigurationProperties(QdrantProperties.class)
public class QdrantAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(VectorStore.class)
    public QdrantVectorStore qdrantVectorStore(QdrantProperties properties) {
        QdrantVectorStore store = new QdrantVectorStore(
                properties.getHost(),
                properties.getPort(),
                properties.getCollection(),
                properties.getDimension(),
                properties.getApiKey(),
                properties.getTimeout()
        );
        store.init();
        return store;
    }
}
