package com.company.kb.vector.pgvector;

import com.company.kb.ai.spi.VectorStore;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import javax.sql.DataSource;

/**
 * PgVector 向量数据库自动配置
 */
@AutoConfiguration
@ConditionalOnClass({PgVectorStore.class, DataSource.class})
@ConditionalOnProperty(name = "kb.vector.provider", havingValue = "pgvector")
@EnableConfigurationProperties(PgVectorProperties.class)
public class PgVectorAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(VectorStore.class)
    public PgVectorStore pgVectorStore(DataSource dataSource, PgVectorProperties properties) {
        PgVectorStore store = new PgVectorStore(
                dataSource,
                properties.getTableName(),
                properties.getDimension()
        );
        if (properties.isAutoInit()) {
            store.init();
        }
        return store;
    }
}
