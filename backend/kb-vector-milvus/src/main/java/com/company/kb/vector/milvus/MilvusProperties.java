package com.company.kb.vector.milvus;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Milvus 配置属性
 */
@ConfigurationProperties(prefix = "kb.vector.milvus")
public class MilvusProperties {

    private String host = "localhost";
    private int port = 19530;
    private String collection = "kb_vectors";
    private int dimension = 1536;
    private String username;
    private String password;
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

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public int getTimeout() { return timeout; }
    public void setTimeout(int timeout) { this.timeout = timeout; }
}
