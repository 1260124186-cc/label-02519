package com.company.kb.ai.provider.pgvector;

import com.company.kb.ai.spi.VectorStore;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/**
 * PGVector 向量数据库配置
 * <p>
 * 基于 PostgreSQL + pgvector 扩展，复用现有 PG 基础设施。
 *
 * <pre>
 * kb.vector:
 *   store-type: pgvector
 *   pgvector:
 *     table-name: kb_vectors
 *     dimension: 1536
 * </pre>
 */
@Slf4j
@Configuration
@ConfigurationProperties(prefix = "kb.vector.pgvector")
@Data
public class PgVectorProviderConfig {

    private String tableName = "kb_vectors";
    private int dimension = 1536;

    @Bean
    @ConditionalOnProperty(name = "kb.vector.store-type", havingValue = "pgvector")
    public VectorStore pgVectorStore(DataSource dataSource) {
        log.info("注册 PGVector 向量存储, table={}, dimension={}", tableName, dimension);
        PgVectorStore store = new PgVectorStore(dataSource, tableName, dimension);
        store.init();
        return store;
    }
}
