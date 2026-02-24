package com.company.kb.ai.provider.milvus;

import com.company.kb.ai.spi.VectorSearchResult;
import com.company.kb.ai.spi.VectorStore;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;

/**
 * Milvus 向量数据库适配实现（模板）
 * <p>
 * 接入 Milvus 时需引入 milvus-sdk-java 依赖并实现以下方法。
 * 本类提供完整的接口骨架和连接生命周期管理。
 *
 * <pre>
 * 依赖（pom.xml）：
 * &lt;dependency&gt;
 *   &lt;groupId&gt;io.milvus&lt;/groupId&gt;
 *   &lt;artifactId&gt;milvus-sdk-java&lt;/artifactId&gt;
 *   &lt;version&gt;2.3.4&lt;/version&gt;
 * &lt;/dependency&gt;
 * </pre>
 */
@Slf4j
public class MilvusVectorStore implements VectorStore {

    private final String host;
    private final int port;
    private final String collectionName;
    // private MilvusServiceClient client; // 取消注释并引入 SDK

    public MilvusVectorStore(String host, int port, String collectionName) {
        this.host = host;
        this.port = port;
        this.collectionName = collectionName;
    }

    @Override
    public void init() {
        log.info("初始化 Milvus 连接: {}:{}, collection={}", host, port, collectionName);
        // client = new MilvusServiceClient(
        //     ConnectParam.newBuilder().withHost(host).withPort(port).build()
        // );
        // 创建 collection（如不存在）
        // ensureCollection();
    }

    @Override
    public void upsert(String id, float[] vector, Map<String, Object> metadata) {
        // List<InsertParam.Field> fields = List.of(
        //     new InsertParam.Field("id", List.of(id)),
        //     new InsertParam.Field("vector", List.of(Arrays.asList(vector))),
        //     new InsertParam.Field("metadata", List.of(toJson(metadata)))
        // );
        // client.insert(InsertParam.newBuilder()
        //     .withCollectionName(collectionName)
        //     .withFields(fields)
        //     .build());
        throw new UnsupportedOperationException("请引入 milvus-sdk-java 并实现此方法");
    }

    @Override
    public void upsertBatch(List<String> ids, List<float[]> vectors, List<Map<String, Object>> metadataList) {
        // 批量插入实现
        throw new UnsupportedOperationException("请引入 milvus-sdk-java 并实现此方法");
    }

    @Override
    public List<VectorSearchResult> search(float[] queryVector, int topK, double scoreThreshold,
                                            Map<String, Object> metadataFilter) {
        // SearchParam searchParam = SearchParam.newBuilder()
        //     .withCollectionName(collectionName)
        //     .withVectors(List.of(Arrays.asList(queryVector)))
        //     .withTopK(topK)
        //     .withMetricType(MetricType.COSINE)
        //     .withExpr(buildFilterExpr(metadataFilter))
        //     .build();
        // SearchResultsWrapper results = new SearchResultsWrapper(
        //     client.search(searchParam).getData().getResults()
        // );
        // return convertResults(results, scoreThreshold);
        throw new UnsupportedOperationException("请引入 milvus-sdk-java 并实现此方法");
    }

    @Override
    public void deleteByIds(List<String> ids) {
        // client.delete(DeleteParam.newBuilder()
        //     .withCollectionName(collectionName)
        //     .withExpr("id in " + ids)
        //     .build());
        throw new UnsupportedOperationException("请引入 milvus-sdk-java 并实现此方法");
    }

    @Override
    public void deleteByDocumentId(Long documentId) {
        // client.delete(DeleteParam.newBuilder()
        //     .withCollectionName(collectionName)
        //     .withExpr("document_id == " + documentId)
        //     .build());
        throw new UnsupportedOperationException("请引入 milvus-sdk-java 并实现此方法");
    }

    @Override
    public boolean isHealthy() {
        // return client.checkHealth().getStatus() == R.Status.Success.getCode();
        return false;
    }

    @Override
    public long count() {
        // return client.getCollectionStatistics(...)
        return -1;
    }

    @Override
    public void close() {
        log.info("关闭 Milvus 连接");
        // if (client != null) client.close();
    }
}
