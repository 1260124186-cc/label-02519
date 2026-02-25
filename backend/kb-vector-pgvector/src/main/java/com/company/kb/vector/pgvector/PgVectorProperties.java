package com.company.kb.vector.pgvector;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * PgVector 配置属性
 */
@ConfigurationProperties(prefix = "kb.vector.pgvector")
public class PgVectorProperties {

    /**
     * 表名
     */
    private String tableName = "kb_vectors";

    /**
     * 向量维度
     */
    private int dimension = 1536;

    /**
     * 是否自动初始化表结构
     */
    private boolean autoInit = true;

    // Getters and Setters
    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public int getDimension() { return dimension; }
    public void setDimension(int dimension) { this.dimension = dimension; }

    public boolean isAutoInit() { return autoInit; }
    public void setAutoInit(boolean autoInit) { this.autoInit = autoInit; }
}
