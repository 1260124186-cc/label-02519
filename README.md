# Internal Knowledge Base - 企业内部知识库系统

## How to Run

### 方式一：Docker Compose（推荐）

只需安装 Docker 和 Docker Compose，一键启动所有服务：

```bash
docker-compose up -d
```

MySQL 会自动初始化数据库和表结构，后端服务等待 MySQL 就绪后自动启动。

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
   mysql -u root -p < backend/src/main/resources/schema.sql
   ```
3. 修改数据库连接配置（按需）：
   ```
   backend/src/main/resources/application.yml
   ```
4. 启动后端服务：
   ```bash
   cd backend
   mvn spring-boot:run
   ```

启动成功后访问：`http://localhost:8080/api`

## Services

| 服务 | 端口 | 说明 |
|------|------|------|
| Backend API | 8080 | Spring Boot 后端服务，提供 RESTful API |
| MySQL | 3306 | 主数据库 |
| 向量数据库 | - | 默认使用内存实现，可切换 Milvus/Qdrant/PGVector |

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

## 测试账号

| 用户ID | 角色 | 权限级别 | 说明 |
|--------|------|----------|------|
| 1 | 管理员 | RESTRICTED（绝密） | 可访问所有文档和分类 |
| 2 | 普通用户 | INTERNAL（内部） | 仅可访问公开和内部级别文档 |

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
- **RAG 检索增强生成**：Query → Embedding → 向量检索 → 上下文组装 → LLM 生成
- **权限前置过滤**：在向量检索阶段即注入权限条件，非查后过滤
- **AI 能力全接口抽象**：EmbeddingService / LlmService / VectorStore / DocumentChunker 均为 SPI 接口，通过配置切换实现

## 技术栈

- Java 17 + Spring Boot 3.2
- MyBatis-Plus + MySQL
- 向量数据库（抽象接口，默认内存实现）
- Lombok + MapStruct + Hutool

## 项目结构

```
label-02519/
├── .gitignore
├── README.md
├── docker-compose.yml
└── backend/                              # 后端服务
    ├── pom.xml
    ├── Dockerfile
    ├── .dockerignore
    └── src/main/
        ├── resources/
        │   ├── application.yml           # 应用配置
        │   └── schema.sql                # 数据库初始化脚本
        └── java/com/company/kb/
            ├── KnowledgeBaseApplication.java
            ├── common/                   # 公共模块
            │   ├── config/
            │   │   └── MybatisPlusConfig.java
            │   ├── enums/
            │   │   ├── DocStatus.java
            │   │   └── PermissionLevel.java
            │   ├── exception/
            │   │   ├── BizException.java
            │   │   └── GlobalExceptionHandler.java
            │   └── result/
            │       └── R.java
            ├── document/                 # 文档模块（CRUD + 向量索引）
            │   ├── controller/
            │   │   └── DocumentController.java
            │   ├── service/
            │   │   └── DocumentService.java
            │   ├── mapper/
            │   │   └── DocumentMapper.java
            │   ├── entity/
            │   │   └── Document.java
            │   └── dto/
            │       ├── DocumentRequest.java
            │       └── DocumentVO.java
            ├── category/                 # 分类模块（树形结构）
            │   ├── controller/
            │   │   └── CategoryController.java
            │   ├── service/
            │   │   └── CategoryService.java
            │   ├── mapper/
            │   │   └── CategoryMapper.java
            │   └── entity/
            │       └── Category.java
            ├── permission/               # 权限模块（前置过滤）
            │   ├── service/
            │   │   └── PermissionService.java
            │   ├── mapper/
            │   │   └── PermissionMapper.java
            │   └── entity/
            │       └── UserPermission.java
            ├── search/                   # 搜索模块（统一检索入口）
            │   ├── controller/
            │   │   └── SearchController.java
            │   ├── service/
            │   │   └── SearchService.java
            │   └── dto/
            │       ├── SearchRequest.java
            │       └── SearchResponse.java
            └── ai/                       # AI 能力层
                ├── spi/                  # 抽象接口
                │   ├── EmbeddingService.java
                │   ├── LlmService.java
                │   ├── VectorStore.java
                │   ├── VectorSearchResult.java
                │   └── DocumentChunker.java
                ├── rag/                  # RAG 流程编排
                │   ├── RagPipeline.java
                │   └── RagResult.java
                └── config/              # 默认实现
                    └── AiDefaultConfig.java
```

## 自测流程

> 前置条件：安装 Docker 和 Docker Compose

### 1. 启动服务

```bash
docker compose up -d --build
```

MySQL 会自动初始化数据库和表结构（执行 `schema.sql`），后端服务等待 MySQL 就绪后自动启动。

验证启动成功：

```bash
docker logs kb-backend
```

看到 `Started KnowledgeBaseApplication` 即表示启动完成。

> 如需清除数据重建：`docker compose down -v && docker compose up -d --build`

### 2. 创建分类（可选，schema.sql 已含初始数据）

```bash
curl -X POST http://localhost:8080/api/categories \
  -H "Content-Type: application/json" \
  -d '{"name":"测试分类","parentId":0,"sortOrder":99}'
```

### 3. 创建文档

```bash
curl -X POST http://localhost:8080/api/documents \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  -d '{
    "title": "Spring Boot 部署指南",
    "content": "## 部署步骤\n1. 打包：mvn clean package\n2. 上传 jar 到服务器\n3. 执行 java -jar xxx.jar\n\n## 注意事项\n- 确保 JDK 17 已安装\n- 配置好数据库连接",
    "summary": "Spring Boot 应用部署流程",
    "categoryId": 1,
    "permissionLevel": "INTERNAL",
    "tags": ["spring-boot","部署","运维"]
  }'
```

返回示例：`{"code":200,"message":"success","data":1234567890}`，其中 `data` 的值就是文档 ID，后续步骤中需要用这个实际数字替换 URL 中的 `{docId}`。

### 4. 发布并索引文档

> ⚠️ 将下方 URL 中的 `{docId}` 替换为第 3 步返回的实际文档 ID（纯数字）

```bash
# 示例：假设第 3 步返回的 data 为 1234567890
curl -X POST http://localhost:8080/api/documents/1234567890/publish \
  -H "X-User-Id: 1"
```

### 5. 查询文档列表（权限过滤验证）

管理员（userId=1，绝密级别）可看到所有文档：

```bash
curl http://localhost:8080/api/documents?page=1&size=10 \
  -H "X-User-Id: 1"
```

普通用户（userId=2，内部级别）只能看到公开和内部文档：

```bash
curl http://localhost:8080/api/documents?page=1&size=10 \
  -H "X-User-Id: 2"
```

### 6. RAG 智能问答

```bash
curl -X POST http://localhost:8080/api/search \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  -d '{"query":"Spring Boot 怎么部署？","useAi":true}'
```

预期返回 `answer`（LLM 生成的回答）和 `sources`（引用来源列表）。

> 默认使用内存向量库 + 伪 Embedding + 回显 LLM，可直接跑通全流程验证架构正确性。接入真实模型后替换 `application.yml` 中的 provider 配置即可。

### 7. 纯向量检索（不走 LLM）

```bash
curl -X POST http://localhost:8080/api/search \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  -d '{"query":"部署","useAi":false}'
```

### 8. 删除文档（含向量索引清理）

> ⚠️ 将下方 URL 中的 `{docId}` 替换为第 3 步返回的实际文档 ID（纯数字）

```bash
# 示例：假设文档 ID 为 1234567890
curl -X DELETE http://localhost:8080/api/documents/1234567890 \
  -H "X-User-Id: 1"
```
