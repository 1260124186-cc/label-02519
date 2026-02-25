package com.company.kb.vector.qdrant;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Qdrant 配置属性
 */
@ConfigurationProperties(prefix = "kb.vector.qdrant")
public class QdrantProperties {

    /**
     * Qdrant 服务器地址
     */
    private String host = "localhost";

    /**
     * Qdrant 服务器端口
     */
    private int port = 6333;

    /**
     * 集合名称
     */
    private String collection = "kb_vectors";

    /**
     * 向量维度
     */
    private int dimension = 1536;

    /**
     * API Key（可选）
     */
    private String apiKey;

    /**
     * 连接超时时间（秒）
     */
    private int timeout = 30;

    // Getters and Setters
    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }

    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }

    public String getCollection() { return collection; }
    public void setCollection(String collection) { this.collection = collection; }

    public int getDimension() { return dimension; }
    public void setDimension(int dimension) { this.dimension = dimension; }

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }

    public int getTimeout() { return timeout; }
    public void setTimeout(int timeout) { this.timeout = timeout; }
}
