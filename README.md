# Internal Knowledge Base - 企业内部知识库系统

## How to Run

### 方式一：Docker Compose（推荐）

只需安装 Docker 和 Docker Compose，一键启动所有服务：

```bash
docker-compose up -d --build
```

MySQL 会自动初始化数据库和表结构，后端服务内置 wait-for-mysql 脚本，会等待 MySQL 完全就绪后再启动 Spring Boot 应用。

停止服务：

```bash
docker-compose down
```

清除数据重建：

```bash
docker-compose down -v
docker-compose up -d --build
```

### 方式二：本地启动

1. 确保已安装 Java 17+ 和 Maven 3.8+
2. 创建 MySQL 数据库并执行初始化脚本：
   ```bash
   mysql -u root -p < backend/kb-app/src/main/resources/schema.sql
   ```
3. 修改数据库连接配置（按需）：
   ```
   backend/kb-app/src/main/resources/application.yml
   ```
4. 启动后端服务：
   ```bash
   cd backend
   mvn spring-boot:run -pl kb-app
   ```

启动成功后访问：`http://localhost:8080/api`

## Services

| 服务 | 端口 | 说明 |
|------|------|------|
| Backend API | 8080 | Spring Boot 后端服务，提供 RESTful API |
| MySQL | 3306 | 主数据库 |
| 向量数据库 | - | 默认使用内存实现，可切换 Milvus/PGVector |

API 接口列表：

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/documents` | 创建文档 |
| POST | `/api/documents/{id}/publish` | 发布并索引文档 |
| GET | `/api/documents` | 文档列表（带权限过滤） |
| GET | `/api/documents/{id}` | 文档详情 |
| DELETE | `/api/documents/{id}` | 删除文档 |
| POST | `/api/search` | 知识检索 / RAG 问答 |
| POST | `/api/categories` | 创建分类 |
| PUT | `/api/categories` | 更新分类 |
| DELETE | `/api/categories/{id}` | 删除分类 |
| GET | `/api/categories/tree` | 分类树 |
| GET | `/api/categories` | 分类列表 |
| GET | `/api/actuator/health` | 健康检查（含向量库状态） |
| GET | `/api/actuator/prometheus` | Prometheus 指标 |
| GET | `/api/swagger-ui/index.html` | Swagger API 文档 |

## 测试账号

| 用户ID | 角色 | 权限级别 | 可执行操作 | 说明 |
|--------|------|----------|------------|------|
| 1 | ADMIN（管理员） | RESTRICTED（绝密） | 全部操作 | 可访问所有文档，可创建/编辑/删除/发布/管理分类和权限 |
| 2 | EDITOR（编辑者） | INTERNAL（内部） | 查看/创建/编辑/发布 | 仅可访问公开和内部级别文档，不可删除和管理权限 |

> 当前版本通过请求头 `X-User-Id` 传递用户身份，后续可扩展为 JWT/OAuth2 认证。

## 题目内容

```
你现在是一个企业级 Java 后端架构师。

我要开发一个【内部知识库系统】（Internal Knowledge Base），用于公司内部技术文档、运维手册、规范制度。

技术约束：
- Java 17
- Spring Boot 3.x
- 单体架构，但模块解耦
- 本地部署优先
- RESTful API
- MySQL 作为主数据库
- 向量数据库作为独立组件（抽象接口，不强绑定实现）
- 后续可扩展权限和 AI 模型

架构要求：
- 模块化 package 设计
- 权限前置（检索阶段过滤）
- RAG（检索增强生成）标准流程
- 所有 AI / 向量能力使用接口抽象，禁止写死实现

请在后续生成的所有代码中遵守以上约束。
```

---

## 项目介绍

企业内部知识库系统，支持技术文档、运维手册、规范制度的统一管理与智能检索。

核心能力：
- **RAG 检索增强生成**：Query → Embedding → 向量检索 → 重排序 → 上下文组装 → LLM 生成
- **权限前置过滤**：在向量检索阶段即注入权限条件，非查后过滤
- **AI 能力全接口抽象**：EmbeddingService / LlmService / VectorStore / DocumentChunker / ResultReranker 均为 SPI 接口，通过配置切换实现
- **Maven 多模块架构**：SPI 接口、默认实现、各 Provider 实现完全分离，可独立编译和替换

## 技术栈

- Java 17 + Spring Boot 3.2
- MyBatis-Plus 3.5.9 + MySQL
- 向量数据库（抽象接口，默认内存实现，可切换 Milvus/PGVector）
- SpringDoc OpenAPI（Swagger UI）
- Spring Boot Actuator + Micrometer + Prometheus
- Caffeine 缓存
- Lombok + MapStruct + Hutool

## 项目结构（Maven 多模块）

```
label-02519/
├── .gitignore
├── README.md
├── docker-compose.yml
└── backend/                                    # 后端服务（Maven 多模块）
    ├── pom.xml                                 # 父 POM（模块编排 + 依赖管理）
    ├── Dockerfile                              # 多模块 Docker 构建（含 wait-for-mysql）
    ├── wait-for-mysql.sh                       # MySQL 就绪等待脚本
    ├── .dockerignore
    │
    ├── kb-spi/                                 # ① SPI 接口模块（零外部依赖）
    │   ├── pom.xml
    │   └── src/main/java/com/company/kb/ai/spi/
    │       ├── EmbeddingService.java           # Embedding 抽象接口
    │       ├── LlmService.java                 # LLM 抽象接口（含流式/Token估算）
    │       ├── VectorStore.java                # 向量库抽象接口（含生命周期）
    │       ├── VectorSearchResult.java         # 检索结果
    │       ├── DocumentChunker.java            # 文档分块抽象接口
    │       ├── ResultReranker.java             # 重排序抽象接口
    │       └── RetryHelper.java                # 重试工具（指数退避）
    │
    ├── kb-ai-default/                          # ② 默认实现模块（开发测试用）
    │   ├── pom.xml
    │   └── src/
    │       ├── main/java/com/company/kb/ai/
    │       │   ├── defaults/
    │       │   │   ├── DefaultEmbeddingService.java    # 伪 Embedding（哈希向量）
    │       │   │   ├── DefaultLlmService.java          # 回显 LLM
    │       │   │   ├── DefaultDocumentChunker.java      # 固定长度分块
    │       │   │   ├── SemanticDocumentChunker.java     # 语义分块（段落/标题边界）
    │       │   │   ├── DefaultResultReranker.java       # 关键词+向量混合重排序
    │       │   │   └── InMemoryVectorStore.java         # 内存向量库
    │       │   └── config/
    │       │       └── AiDefaultConfig.java             # 默认实现自动装配
    │       └── test/                                    # 23 个单元测试
    │
    ├── kb-ai-openai/                           # ③ OpenAI Provider 模块
    │   ├── pom.xml
    │   └── src/main/java/com/company/kb/ai/provider/openai/
    │       ├── OpenAiProviderConfig.java        # 配置（@ConditionalOnProperty）
    │       ├── OpenAiEmbeddingService.java      # OpenAI Embedding（含重试）
    │       └── OpenAiLlmService.java            # OpenAI Chat（含重试/流式/Token计数）
    │
    ├── kb-ai-ollama/                           # ④ Ollama Provider 模块
    │   ├── pom.xml
    │   └── src/main/java/com/company/kb/ai/provider/ollama/
    │       ├── OllamaProviderConfig.java        # 配置
    │       ├── OllamaEmbeddingService.java      # Ollama Embedding
    │       └── OllamaLlmService.java            # Ollama Chat
    │
    └── kb-app/                                 # ⑤ 主应用模块
        ├── pom.xml
        └── src/
            ├── main/
            │   ├── resources/
            │   │   ├── application.yml
            │   │   └── schema.sql
            │   └── java/com/company/kb/
            │       ├── KnowledgeBaseApplication.java
            │       ├── common/                         # 公共模块
            │       │   ├── config/                     # MybatisPlus/OpenAPI/Cache/Async/限流/指标
            │       │   ├── enums/                      # DocStatus/PermissionLevel
            │       │   ├── exception/                  # BizException/GlobalExceptionHandler
            │       │   ├── result/                     # R<T> 统一响应
            │       │   └── security/                   # XSS过滤/SQL注入检测/数据脱敏
            │       ├── document/                       # 文档模块（CRUD + 缓存 + 异步索引）
            │       ├── category/                       # 分类模块（树形结构 + 缓存）
            │       ├── permission/                     # 权限模块（RBAC + 前置过滤）
            │       ├── search/                         # 搜索模块（统一检索入口）
            │       └── ai/
            │           ├── rag/                        # RAG 流程编排（含重排序）
            │           └── provider/
            │               ├── milvus/                 # Milvus 适配模板
            │               └── pgvector/               # PGVector 完整实现
            └── test/                                   # 61 个测试
                └── java/com/company/kb/
                    ├── document/service/               # DocumentService 10 个用例
                    ├── document/controller/             # MockMvc 7 个用例
                    ├── category/service/                # CategoryService 6 个用例
                    ├── permission/service/              # PermissionService 8 个用例
                    ├── search/service/                  # SearchService 2 个用例
                    ├── ai/rag/                          # RagPipeline 3 个用例
                    ├── common/exception/                # GlobalExceptionHandler 3 个用例
                    ├── common/security/                 # XSS/SQL注入/脱敏 19 个用例
                    └── integration/                     # RAG 全流程集成 3 个用例
```

## 多模块依赖关系

```
kb-spi（纯接口，零依赖）
  ↑
  ├── kb-ai-default（默认实现）
  ├── kb-ai-openai（OpenAI 实现）
  └── kb-ai-ollama（Ollama 实现）
        ↑
        └── kb-app（主应用，按需引入 Provider）
```

切换 AI Provider 只需修改 `application.yml`，无需改代码：

```yaml
# 使用 OpenAI
kb.ai:
  embedding-provider: openai
  llm-provider: openai
  openai:
    api-key: sk-xxx
    base-url: https://api.openai.com/v1

# 使用 Ollama（本地部署）
kb.ai:
  embedding-provider: ollama
  llm-provider: ollama
  ollama:
    base-url: http://localhost:11434

# 使用 PGVector 替代内存向量库
kb.vector:
  store-type: pgvector
  pgvector:
    table-name: kb_vectors
    dimension: 1536
```

## 自测流程

> 前置条件：安装 Docker 和 Docker Compose

### 1. 启动服务

```bash
docker compose up -d --build
```

预期：容器构建并启动成功，MySQL 健康检查通过后 backend 自动启动

### 2. 等待服务就绪

```bash
docker compose logs -f backend
```

预期：日志输出 `Started KnowledgeBaseApplication`，按 `Ctrl+C` 退出日志跟踪

### 3. 健康检查

```bash
curl -s http://localhost:8080/api/actuator/health
```

预期：`{"status":"UP"}`

### 4. 查看分类树

```bash
curl -s http://localhost:8080/api/categories/tree -H "X-User-Id: 1"
```

预期：返回 3 个顶级分类（技术文档、运维手册、规范制度）及其子分类

### 5. 创建文档

```bash
DOC_ID=$(curl -s -X POST http://localhost:8080/api/documents \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  -d '{"title":"Spring Boot 部署指南","content":"## 部署步骤\n1. 打包 mvn package\n2. 执行 java -jar","summary":"部署流程","categoryId":1,"permissionLevel":"INTERNAL","tags":["部署"]}' | grep -o '"data":[0-9]*' | cut -d: -f2) && echo "文档ID: $DOC_ID"
```

预期：输出 `文档ID: <数字>`，如 `文档ID: 1893456789012345678`

### 6. 发布文档

⚠️ 将下方 `${DOC_ID}` 替换为上一步返回的实际数字 ID

```bash
curl -s -X POST "http://localhost:8080/api/documents/${DOC_ID}/publish" -H "X-User-Id: 1"
```

预期：`{"code":200,"message":"success"}`

### 7. RAG 智能问答

```bash
curl -s -X POST http://localhost:8080/api/search \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  -d '{"query":"deploy","useAi":true}'
```

预期：返回 JSON 包含 `answer`（LLM 回答）和 `sources`（引用来源）

### 8. 纯向量检索

```bash
curl -s -X POST http://localhost:8080/api/search \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  -d '{"query":"deploy","useAi":false}'
```

预期：返回 JSON 包含 `hits` 列表，每项有 `documentId`、`snippet`、`score`

### 9. 权限验证 — 管理员 vs 普通用户

```bash
# 管理员（userId=1）查看文档
curl -s "http://localhost:8080/api/documents?page=1&size=10" -H "X-User-Id: 1"

# 普通用户（userId=2）查看文档
curl -s "http://localhost:8080/api/documents?page=1&size=10" -H "X-User-Id: 2"
```

预期：两个用户都能看到 INTERNAL 级别文档；如果创建了 RESTRICTED 级别文档，普通用户看不到

### 10. RBAC 操作权限验证

```bash
# 普通用户尝试删除文档（应被拒绝）
curl -s -X DELETE "http://localhost:8080/api/documents/${DOC_ID}" -H "X-User-Id: 2"
```

预期：返回 403，`"message":"无权执行此操作: DELETE"`

### 11. 删除文档

```bash
curl -s -X DELETE "http://localhost:8080/api/documents/${DOC_ID}" -H "X-User-Id: 1"
```

预期：`{"code":200,"message":"success"}`

### 12. 清理服务

```bash
docker compose down -v
```

预期：容器和数据卷清理完成
