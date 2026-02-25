package com.company.kb.vector.pgvector;

import com.company.kb.ai.spi.VectorSearchResult;
import com.company.kb.ai.spi.VectorStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

/**
 * PGVector 向量数据库实现
 * <p>
 * 基于 PostgreSQL + pgvector 扩展，适用于中小规模场景。
 * 无需额外部署向量数据库，复用现有 PostgreSQL 基础设施。
 *
 * <pre>
 * 前置条件：
 * 1. PostgreSQL 安装 pgvector 扩展：CREATE EXTENSION IF NOT EXISTS vector;
 * 2. 引入 JDBC 驱动（已包含在 Spring Boot 中）
 *
 * 建表 SQL：
 * CREATE TABLE IF NOT EXISTS kb_vectors (
 *   id VARCHAR(128) PRIMARY KEY,
 *   embedding vector(384),
 *   metadata JSONB NOT NULL DEFAULT '{}',
 *   created_at TIMESTAMP DEFAULT NOW()
 * );
 * CREATE INDEX IF NOT EXISTS idx_kb_vectors_embedding ON kb_vectors USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100);
 * CREATE INDEX IF NOT EXISTS idx_kb_vectors_doc_id ON kb_vectors ((metadata->>'document_id'));
 * </pre>
 *
 * @see <a href="https://github.com/pgvector/pgvector">pgvector GitHub</a>
 */
@Slf4j
public class PgVectorStore implements VectorStore {

    private final DataSource dataSource;
    private final String tableName;
    private final int dimension;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public PgVectorStore(DataSource dataSource, String tableName, int dimension) {
        this.dataSource = dataSource;
        this.tableName = tableName;
        this.dimension = dimension;
    }

    @Override
    public void init() {
        log.info("初始化 PGVector 存储, table={}, dimension={}", tableName, dimension);
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE EXTENSION IF NOT EXISTS vector");
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS %s (
                        id VARCHAR(128) PRIMARY KEY,
                        embedding vector(%d),
                        metadata JSONB NOT NULL DEFAULT '{}',
                        created_at TIMESTAMP DEFAULT NOW()
                    )
                    """.formatted(tableName, dimension));
            stmt.execute("""
                    CREATE INDEX IF NOT EXISTS idx_%s_embedding
                    ON %s USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100)
                    """.formatted(tableName, tableName));
            log.info("PGVector 表和索引初始化完成");
        } catch (SQLException e) {
            log.error("PGVector 初始化失败", e);
            throw new RuntimeException("PGVector 初始化失败", e);
        }
    }

    @Override
    public void upsert(String id, float[] vector, Map<String, Object> metadata) {
        String sql = """
                INSERT INTO %s (id, embedding, metadata) VALUES (?, ?::vector, ?::jsonb)
                ON CONFLICT (id) DO UPDATE SET embedding = EXCLUDED.embedding, metadata = EXCLUDED.metadata
                """.formatted(tableName);
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            ps.setString(2, vectorToString(vector));
            ps.setString(3, objectMapper.writeValueAsString(metadata));
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("PGVector upsert 失败", e);
        }
    }

    @Override
    public void upsertBatch(List<String> ids, List<float[]> vectors, List<Map<String, Object>> metadataList) {
        String sql = """
                INSERT INTO %s (id, embedding, metadata) VALUES (?, ?::vector, ?::jsonb)
                ON CONFLICT (id) DO UPDATE SET embedding = EXCLUDED.embedding, metadata = EXCLUDED.metadata
                """.formatted(tableName);
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            conn.setAutoCommit(false);
            for (int i = 0; i < ids.size(); i++) {
                ps.setString(1, ids.get(i));
                ps.setString(2, vectorToString(vectors.get(i)));
                ps.setString(3, objectMapper.writeValueAsString(metadataList.get(i)));
                ps.addBatch();
                if ((i + 1) % 500 == 0) {
                    ps.executeBatch();
                }
            }
            ps.executeBatch();
            conn.commit();
            conn.setAutoCommit(true);
            log.info("PGVector 批量写入 {} 条", ids.size());
        } catch (Exception e) {
            throw new RuntimeException("PGVector 批量 upsert 失败", e);
        }
    }

    @Override
    public List<VectorSearchResult> search(float[] queryVector, int topK, double scoreThreshold,
                                            Map<String, Object> metadataFilter) {
        StringBuilder where = new StringBuilder("WHERE 1=1");
        if (metadataFilter != null) {
            if (metadataFilter.containsKey("max_permission_level")) {
                where.append(" AND (metadata->>'permission_level')::int <= ")
                        .append(metadataFilter.get("max_permission_level"));
            }
            if (metadataFilter.containsKey("category_ids")) {
                where.append(" AND (metadata->>'category_id')::bigint = ANY(ARRAY")
                        .append(metadataFilter.get("category_ids")).append("::bigint[])");
            }
        }

        String sql = """
                SELECT id, metadata, 1 - (embedding <=> ?::vector) AS score
                FROM %s %s
                ORDER BY embedding <=> ?::vector
                LIMIT ?
                """.formatted(tableName, where);

        List<VectorSearchResult> results = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            String vecStr = vectorToString(queryVector);
            ps.setString(1, vecStr);
            ps.setString(2, vecStr);
            ps.setInt(3, topK);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    double score = rs.getDouble("score");
                    if (score < scoreThreshold) continue;

                    Map<String, Object> meta = objectMapper.readValue(
                            rs.getString("metadata"),
                            objectMapper.getTypeFactory().constructMapType(HashMap.class, String.class, Object.class));

                    results.add(VectorSearchResult.builder()
                            .id(rs.getString("id"))
                            .score(score)
                            .content(meta.getOrDefault("content", "").toString())
                            .metadata(meta)
                            .build());
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("PGVector 检索失败", e);
        }
        return results;
    }

    @Override
    public void deleteByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) return;
        String placeholders = String.join(",", ids.stream().map(i -> "?").toList());
        String sql = "DELETE FROM %s WHERE id IN (%s)".formatted(tableName, placeholders);
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < ids.size(); i++) {
                ps.setString(i + 1, ids.get(i));
            }
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("PGVector 删除失败", e);
        }
    }

    @Override
    public void deleteByDocumentId(Long documentId) {
        String sql = "DELETE FROM %s WHERE (metadata->>'document_id')::bigint = ?".formatted(tableName);
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, documentId);
            int deleted = ps.executeUpdate();
            log.info("PGVector 按文档删除, docId={}, deleted={}", documentId, deleted);
        } catch (SQLException e) {
            throw new RuntimeException("PGVector 按文档删除失败", e);
        }
    }

    @Override
    public boolean isHealthy() {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT 1")) {
            return rs.next();
        } catch (SQLException e) {
            return false;
        }
    }

    @Override
    public long count() {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + tableName)) {
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            return -1;
        }
    }

    @Override
    public int dimension() {
        return dimension;
    }

    @Override
    public String getType() {
        return "pgvector";
    }

    @Override
    public void close() {
        log.info("PGVector 存储关闭（连接池由 DataSource 管理）");
    }

    private String vectorToString(float[] vector) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(vector[i]);
        }
        sb.append("]");
        return sb.toString();
    }
}
