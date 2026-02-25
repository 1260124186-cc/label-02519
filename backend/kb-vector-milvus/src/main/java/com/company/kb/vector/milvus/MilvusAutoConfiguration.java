package com.company.kb.vector.milvus;

import com.company.kb.ai.spi.VectorStore;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Milvus 向量数据库自动配置
 */
@AutoConfiguration
@ConditionalOnClass(MilvusVectorStore.class)
@ConditionalOnProperty(name = "kb.vector.provider", havingValue = "milvus")
@EnableConfigurationProperties(MilvusProperties.class)
public class MilvusAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(VectorStore.class)
    public MilvusVectorStore milvusVectorStore(MilvusProperties properties) {
        MilvusVectorStore store = new MilvusVectorStore(
                properties.getHost(),
                properties.getPort(),
                properties.getCollection(),
                properties.getDimension()
        );
        store.init();
        return store;
    }
}
