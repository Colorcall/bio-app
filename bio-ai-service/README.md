# Bio AI Service

生物多样性AI智能服务 - 基于Python FastAPI构建

## 功能特性

- **知识库管理** - 文档上传、解析、向量化存储
- **RAG对话** - 基于知识库的智能问答
- **数据分析** - 生物多样性数据智能分析
- **报告生成** - 自动生成调查报告
- **Text-to-SQL** 🆕 - 自然语言查询数据库，AI解读结果
- **Agent工作流** 🆕 - 可视化工作流编排，DAG执行引擎
- **Wiki知识百科** 🆕 - LLM驱动的知识百科，自动从文档/分析结果生成Wiki页面，支持智能问答、知识图谱、RAG混合检索、维护巡检

## 技术栈

| 组件 | 技术选型 |
|------|----------|
| Web框架 | FastAPI |
| LLM框架 | LangChain + LlamaIndex |
| 向量数据库 | Qdrant |
| 文档处理 | Unstructured |
| 嵌入模型 | BGE-small-zh |

## 快速开始

### 环境要求

- Python 3.10+
- Redis (与Java后端共享)
- MySQL (可选，用于对话历史)
- Qdrant (向量数据库)

### 安装依赖

```bash
cd bio-ai-service

# 创建虚拟环境
python -m venv venv
source venv/bin/activate  # Linux/Mac
# or: venv\Scripts\activate  # Windows

# 安装依赖
pip install -r requirements.txt
```

### 配置环境变量

```bash
# 复制环境变量模板
cp .env.sample .env

# 编辑配置
vim .env
```

### 启动服务

```bash
# 开发模式
python -m app.main

# 或使用uvicorn
uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
```

### 访问API文档

启动后访问: http://localhost:8000/ai-api/v1/docs

## API接口

### 健康检查

```bash
# 基础健康检查
curl http://localhost:8000/ai-api/v1/health

# 认证检查
curl http://localhost:8000/ai-api/v1/health/auth \
  -H "Authorization: Bearer your-token"

# 租户检查
curl http://localhost:8000/ai-api/v1/health/tenant \
  -H "Authorization: Bearer your-token"
```

## 与Java后端集成

### 认证机制

本服务复用Java后端的OAuth2认证：
- Token存储在Redis: `oauth2_access_token:{token}`
- Python服务直接读取Redis验证Token
- 无需重复实现用户系统

### 多租户

- 租户ID从Token或Header获取
- 向量库按tenant_id隔离数据
- 所有数据操作自动带租户过滤

### 租户数据库用户隔离 🆕

为了实现数据源级别的租户隔离，系统支持为每个租户创建专属的MySQL数据库用户。

#### 工作流程

1. **创建租户数据库用户** - 为租户创建专属MySQL用户
2. **授权数据库访问** - 授予用户对特定数据库的访问权限
3. **创建数据源** - 使用租户专属用户创建数据源连接

#### API示例

```bash
# 1. 创建租户数据库用户（自动生成用户名和密码）
curl -X POST http://localhost:8000/ai-api/v1/tenant-db-users \
  -H "Authorization: Bearer your-token" \
  -H "Content-Type: application/json" \
  -d '{
    "privileges": "SELECT,INSERT,UPDATE,DELETE",
    "target_databases": ["my_database"]
  }'

# 响应示例:
# {
#   "code": 0,
#   "data": {
#     "id": 1,
#     "db_username": "tenant_1_abc123",
#     "db_password": "生成的安全密码",
#     "mysql_user_created": true
#   }
# }

# 2. 使用租户用户创建数据源
curl -X POST http://localhost:8000/ai-api/v1/datasource \
  -H "Authorization: Bearer your-token" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "我的数据库",
    "type": "mysql",
    "host": "localhost",
    "port": 3306,
    "database": "my_database",
    "username": "tenant_1_abc123",
    "password": "之前生成的密码"
  }'

# 3. 查看租户的所有数据库用户
curl http://localhost:8000/ai-api/v1/tenant-db-users \
  -H "Authorization: Bearer your-token"

# 4. 授权用户访问新数据库
curl -X POST http://localhost:8000/ai-api/v1/tenant-db-users/1/grant \
  -H "Authorization: Bearer your-token" \
  -H "Content-Type: application/json" \
  -d '{
    "database_name": "another_database",
    "privileges": "SELECT"
  }'
```

#### 配置选项

| 配置项 | 说明 | 默认值 |
|--------|------|--------|
| `ENFORCE_TENANT_DB_USER` | 是否强制数据源使用租户专属用户 | `true` |

当 `ENFORCE_TENANT_DB_USER=true` 时，创建数据源必须使用租户专属的数据库用户，否则会被拒绝。

#### 权限级别

| 级别 | 权限 |
|------|------|
| READ_ONLY | SELECT |
| READ_WRITE | SELECT,INSERT,UPDATE,DELETE |
| FULL | SELECT,INSERT,UPDATE,DELETE,CREATE,DROP,ALTER,INDEX |

## 测试

```bash
# 运行测试
pytest tests/ -v

# 带覆盖率
pytest tests/ -v --cov=app
```

## Docker部署

```bash
# 构建镜像
docker build -t bio-ai-service .

# 运行容器
docker-compose up -d
```

## 目录结构

```
bio-ai-service/
├── app/
│   ├── __init__.py
│   ├── main.py              # FastAPI入口
│   ├── api/v1/              # API路由
│   │   ├── health.py        # 健康检查
│   │   ├── chat.py          # AI对话
│   │   ├── knowledge.py     # 知识库
│   │   ├── datasource.py    # 数据源管理 ✨
│   │   ├── data_chat.py     # 数据对话 ✨
│   │   └── report.py        # 报告生成
│   ├── core/                # 核心模块
│   │   ├── auth.py          # OAuth2认证
│   │   ├── tenant.py        # 多租户
│   │   ├── config.py        # 配置管理
│   │   └── response.py      # 统一响应
│   ├── rag/                 # RAG引擎
│   ├── knowledge/           # 知识库处理
│   ├── datasource/          # 数据源模块 ✨
│   │   ├── models.py        # 数据模型
│   │   └── connection_manager.py  # 连接管理
│   ├── text2sql/            # Text-to-SQL模块 ✨
│   │   ├── schema_extractor.py    # Schema提取
│   │   ├── sql_generator.py       # SQL生成
│   │   ├── sql_validator.py       # SQL校验
│   │   ├── sql_executor.py        # SQL执行
│   │   └── result_interpreter.py  # 结果解释
│   ├── workflow/            # 工作流模块 ✨
│   │   ├── models.py        # 工作流模型
│   │   ├── engine.py        # DAG执行引擎
│   │   ├── tools.py         # 内置工具库
│   │   └── templates.py     # 预置模板
│   └── services/            # 业务服务
├── tests/                   # 测试
├── templates/               # 报告模板
├── requirements.txt         # 依赖
├── Dockerfile
└── docker-compose.yml
```

## 开发进度

- [x] Phase 0: 环境准备
- [x] Phase 1: 基础骨架与认证
- [x] Phase 2: 观测、限流与可靠性
- [x] Phase 3: 知识库管线
- [x] Phase 4: RAG对话
- [x] Phase 5: 生物数据分析与报告
- [x] Phase 6: 部署与联调
- [x] Phase 7: Text-to-SQL 数据对话 ✨
- [x] Phase 8: Agent 工作流编排 ✨

## Phase 8 功能 (工作流编排) ✨

### 工作流管理
```bash
# 创建工作流
curl -X POST http://localhost:8000/ai-api/v1/workflow \
  -H "Authorization: Bearer {token}" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "智能问答工作流",
    "description": "先搜索知识库，无结果则查询数据库",
    "nodes": [...],
    "edges": [...]
  }'

# 使用模板创建工作流
curl -X POST "http://localhost:8000/ai-api/v1/workflow/templates/smart_qa/use?name=我的问答工作流" \
  -H "Authorization: Bearer {token}"

# 激活工作流
curl -X POST http://localhost:8000/ai-api/v1/workflow/{workflow_id}/activate \
  -H "Authorization: Bearer {token}"
```

### 执行工作流
```bash
# 执行工作流（同步）
curl -X POST http://localhost:8000/ai-api/v1/workflow/{workflow_id}/execute \
  -H "Authorization: Bearer {token}" \
  -H "Content-Type: application/json" \
  -d '{
    "input_data": {
      "question": "查询物种分布情况",
      "kb_id": "xxx",
      "datasource_id": "yyy"
    },
    "async_mode": false
  }'

# 查看执行记录
curl http://localhost:8000/ai-api/v1/workflow/executions \
  -H "Authorization: Bearer {token}"

# 人工确认（用于HUMAN节点）
curl -X POST http://localhost:8000/ai-api/v1/workflow/executions/{execution_id}/confirm \
  -H "Authorization: Bearer {token}" \
  -H "Content-Type: application/json" \
  -d '{
    "node_id": "human_review",
    "action": "approve",
    "comment": "已审核通过"
  }'
```

### 节点类型
| 类型 | 说明 |
|------|------|
| `start` | 开始节点 |
| `end` | 结束节点 |
| `llm` | LLM调用，支持提示词模板 |
| `tool` | 工具调用 |
| `condition` | 条件分支 |
| `parallel` | 并行执行 |
| `human` | 人工确认 |
| `code` | Python代码执行 |
| `merge` | 分支合并 |

### 内置工具
| 工具 | 说明 |
|------|------|
| `knowledge_search` | 知识库搜索 |
| `sql_query` | Text-to-SQL查询 |
| `analyze_data` | AI数据分析 |
| `generate_report` | 生成报告 |
| `http_request` | HTTP请求 |
| `send_notification` | 发送通知 |

### 预置模板
- **智能问答** - 知识库→条件判断→LLM回答/SQL查询
- **数据分析报告** - 查询→分析→报告→通知
- **物种监测预警** - 获取数据→分析→条件→预警/记录

---

## Phase 7 功能 (Text-to-SQL) ✨

### 数据源管理
```bash
# 测试数据源连接
curl -X POST http://localhost:8000/ai-api/v1/datasource/test \
  -H "Authorization: Bearer {token}" \
  -H "Content-Type: application/json" \
  -d '{
    "type": "mysql",
    "host": "localhost",
    "port": 3306,
    "database": "biodiversity",
    "username": "root",
    "password": "123456"
  }'

# 创建数据源
curl -X POST http://localhost:8000/ai-api/v1/datasource \
  -H "Authorization: Bearer {token}" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "生物多样性数据库",
    "type": "mysql",
    "host": "localhost",
    "port": 3306,
    "database": "biodiversity",
    "username": "root",
    "password": "123456",
    "description": "包含物种、保护区等核心数据"
  }'

# 获取数据库Schema
curl http://localhost:8000/ai-api/v1/datasource/{datasource_id}/schema \
  -H "Authorization: Bearer {token}"
```

### 自然语言数据查询
```bash
# Text-to-SQL查询
curl -X POST http://localhost:8000/ai-api/v1/data-chat/query \
  -H "Authorization: Bearer {token}" \
  -H "Content-Type: application/json" \
  -d '{
    "datasource_id": "{datasource_id}",
    "question": "查询物种数量最多的前10个保护区",
    "show_sql": true,
    "interpret_result": true
  }'

# 直接执行SQL
curl -X POST http://localhost:8000/ai-api/v1/data-chat/execute-sql \
  -H "Authorization: Bearer {token}" \
  -H "Content-Type: application/json" \
  -d '{
    "datasource_id": "{datasource_id}",
    "sql": "SELECT name, COUNT(*) FROM species GROUP BY category"
  }'

# 导出CSV
curl -X POST http://localhost:8000/ai-api/v1/data-chat/export-csv \
  -H "Authorization: Bearer {token}" \
  -H "Content-Type: application/json" \
  -d '{
    "datasource_id": "{datasource_id}",
    "sql": "SELECT * FROM species LIMIT 100"
  }' -o result.csv
```

### 安全特性
- **只读模式**: 只允许SELECT查询，禁止INSERT/UPDATE/DELETE/DROP等
- **SQL注入防护**: 检测并拒绝SQL注入攻击
- **结果限制**: 默认最多返回10000行
- **执行超时**: 30秒超时保护
- **多租户隔离**: 数据源按租户隔离

---

## Phase 6 功能

### 快速部署
```bash
cd deploy

# 配置环境变量
cp .env.prod.template .env.prod
vim .env.prod

# 启动服务
./start.sh start

# 查看状态
./start.sh status

# 健康检查
./start.sh health
```

### 部署文件
- `deploy/nginx.conf` - Nginx反向代理配置
- `deploy/docker-compose.prod.yml` - 生产环境Docker配置
- `deploy/.env.prod.template` - 环境变量模板
- `deploy/start.sh` - 服务管理脚本

### 文档
- `docs/API.md` - API接口文档
- `docs/DEPLOYMENT.md` - 部署指南

## Phase 5 功能

### 快速分析
```bash
# 快速分析问题
curl "http://localhost:8000/ai-api/v1/analysis/quick?question=中国有哪些珍稀濒危动物" \
  -H "Authorization: Bearer {token}"
```

### 生物多样性指标
```bash
# 获取指标（香农指数、辛普森指数等）
curl http://localhost:8000/ai-api/v1/analysis/metrics \
  -H "Authorization: Bearer {token}"
```

### 分析报告
```bash
# 一键生成报告
curl -X POST http://localhost:8000/ai-api/v1/reports/generate \
  -H "Authorization: Bearer {token}" \
  -H "Content-Type: application/json" \
  -d '{
    "analysis_type": "species_distribution",
    "title": "物种分布分析报告",
    "include_charts": true,
    "include_ai_insights": true
  }'

# 获取报告HTML
curl http://localhost:8000/ai-api/v1/reports/{report_id}/html \
  -H "Authorization: Bearer {token}"
```

### 分析类型
- `species_distribution` - 物种分布分析
- `biodiversity_index` - 生物多样性指数
- `conservation_status` - 保护状况分析
- `habitat_assessment` - 栖息地评估
- `threat_analysis` - 威胁因素分析
- `custom` - 自定义分析

## Phase 4 功能

### RAG对话
```bash
# 非流式对话
curl -X POST http://localhost:8000/ai-api/v1/chat \
  -H "Authorization: Bearer {token}" \
  -H "Content-Type: application/json" \
  -d '{
    "message": "什么是生物多样性？",
    "knowledge_base_id": "{kb_id}",
    "stream": false
  }'

# 流式对话（SSE）
curl -N http://localhost:8000/ai-api/v1/chat \
  -H "Authorization: Bearer {token}" \
  -H "Content-Type: application/json" \
  -d '{
    "message": "濒危物种有哪些？",
    "knowledge_base_id": "{kb_id}",
    "stream": true
  }'
```

### LLM多模型支持
- DeepSeek（优先）
- Qwen（备选）
- Mock（兜底/测试）
- 自动降级机制

### 会话管理
```bash
# 列出会话
curl http://localhost:8000/ai-api/v1/conversations -H "Authorization: Bearer {token}"

# 创建会话
curl -X POST "http://localhost:8000/ai-api/v1/conversations?title=新会话" \
  -H "Authorization: Bearer {token}"

# 获取会话详情（含消息历史）
curl http://localhost:8000/ai-api/v1/conversations/{conv_id} \
  -H "Authorization: Bearer {token}"
```

## Phase 3 功能

### 知识库管理
```bash
# 创建知识库
curl -X POST http://localhost:8000/ai-api/v1/knowledge-bases \
  -H "Authorization: Bearer {token}" \
  -H "Content-Type: application/json" \
  -d '{"name": "生物多样性知识库", "description": "包含物种信息"}'

# 列出知识库
curl http://localhost:8000/ai-api/v1/knowledge-bases \
  -H "Authorization: Bearer {token}"
```

### 文档上传
- 支持格式：PDF、Word、Excel、TXT、Markdown、CSV
- 自动解析、分割、向量化
- 按租户隔离存储

### 向量搜索
```bash
# 搜索知识库
curl "http://localhost:8000/ai-api/v1/knowledge-bases/{kb_id}/search?q=濒危物种&top_k=5" \
  -H "Authorization: Bearer {token}"
```

### 多租户隔离
- 知识库按 tenant_id 隔离
- 向量库 payload 强制写入 tenant_id
- 搜索时自动过滤租户数据

## Phase 2 功能

### JSON日志
- 结构化JSON格式日志
- 自动注入 trace_id、tenant_id、user_id
- 支持追踪ID传播（X-Trace-ID header）

### Prometheus指标
```bash
# 访问指标端点
curl http://localhost:8000/ai-api/v1/metrics
```
- `bio_ai_requests_total` - 请求计数
- `bio_ai_request_duration_seconds` - 请求延迟
- `bio_ai_errors_total` - 错误计数
- `bio_ai_llm_*` - LLM调用指标
- `bio_ai_java_api_*` - Java API调用指标

### 限流
- 默认60请求/分钟
- 响应头包含限流信息
- 健康检查端点免限流

### 熔断器
- Java API客户端熔断
- LLM API客户端熔断
- 自动恢复机制

### SSE流式响应
```bash
# 测试SSE
curl -N "http://localhost:8000/ai-api/v1/stream/test?count=3"
```

## Modify Description

| 日期 | 修改内容 |
|-----|---------|
| 2025-01-XX | 更新 DATA_TALK_BI_PERMISSION_UPGRADE.md v4.0：新增数据分析模块升级（§15）、分析报告模块升级（§16）、工作流管理模块升级（§17）、前端集成方案（§18）、详细开发任务清单（§19）。参考 DB-GPT 的 ChatDashboard、ReportGenerationAgent、AWEL 模式。 |
| 2025-12-25 | 修复知识库文档处理：当 Qdrant 向量入库失败时不再将文档标记为 completed 且分块数为 0；改为写入失败状态和明确错误信息，避免"上传成功但分块为 0"的误导展示。 |
| 2025-12-25 | 添加 PDF/Word/Excel 解析依赖（pypdf、python-docx、openpyxl）到 requirements.txt，修复文档内容无法提取导致向量检索无结果的问题。前端文档管理页面新增"重新处理所有文档"按钮，支持批量重新处理已上传文档。 |
| 2025-12-25 | 修复知识库搜索页面404问题：1) search.vue使用computed获取路由参数避免undefined；2) permission.ts在动态路由加载后显式添加bio-ai路由确保不被404通配路由覆盖。 |
| 2025-12-25 | 修复向量搜索API错误：qdrant-client 1.7.0使用search()方法而非query_points()，修正vector_store.py中的API调用。 |
| 2025-12-25 | 前端搜索页面增强：添加知识库下拉选择器，支持在不同知识库间切换搜索，无需返回列表页。 |
| 2025-12-25 | 支持跨知识库搜索：前端知识库选择器改为多选，后端新增 `/knowledge-bases/search` 端点支持同时搜索多个知识库并合并结果。 |
| 2025-12-25 | 修复数据分析数据库连接问题：将 bio_ai_datasource 表中的 host 从 localhost/127.0.0.1 更新为 host.docker.internal，解决 Docker 容器内无法连接宿主机 MySQL 的问题。 |
| 2025-12-25 | 修复 RAG 对话无法检索知识库内容问题：将 retriever.py 中的默认分数阈值从 0.5 降低到 0.3，top_k 从 3 增加到 5，解决因 mock embedder 导致相似度分数偏低而检索不到内容的问题。 |
| 2025-12-25 | 安装 sentence-transformers 和 torch 依赖，启用 BGE-small-zh-v1.5 真实嵌入模型（512维），显著提升向量检索的语义相似度质量。需重新处理文档以使用新嵌入。 |
| 2025-12-25 | 修复前端对话历史显示问题：index.vue 和 history.vue 中的 API 响应处理逻辑改为支持多种格式（直接数组、code=0、code=200），解决会话列表和消息历史无法加载的问题。 |
| 2025-12-25 | 修复对话字段命名问题：后端 ConversationInfo 和 ConversationDetail 模型添加 camelCase 别名（messageCount、createdAt、updatedAt、knowledgeBaseId），确保 JSON 序列化使用前端期望的驼峰命名。前端 history.vue 兼容单个 knowledgeBaseId 和数组 knowledgeBaseIds。 |
| 2025-12-25 | 修复对话历史页面问题：1) 添加 datetime JSON encoder 解决 Invalid Date 显示问题；2) 修复前端 delete 响应处理兼容多种格式；3) formatDate 函数增加 null/invalid 日期处理。 |
| 2025-12-25 | 对话历史页面新增多选批量删除功能：添加复选框列、批量删除按钮，支持选中多条记录一次性删除。 |
| 2025-12-25 | 增强版趋势分析API：新增 POST `/analysis/trend` 端点，支持多时间粒度（年/季/月/周/日）、同比/环比对比（YoY/MoM）、异常检测、智能洞察生成、VizSpec图表规范。新增 TrendAnalysisRequest/TrendAnalysisResponse 等模型。 |
| 2025-12-25 | 报告模板系统（Phase 4）：新增 `/report-templates` CRUD API，支持系统预设模板（物种分布分析、保护状况评估、生物多样性指数）和自定义模板，支持基于模板生成报告。新增 ReportTemplate/ReportSection/TemplateVariable 等模型。 |
| 2025-12-25 | 增强可观测性/审计（Phase 7）：新增 DataTalk 指标（datatalk_queries_total, trend_analysis_total, report_gen_total, anomalies_detected_total），审计日志系统（AuditEntry, AuditAction），新增 `/audit-logs` 和 `/audit-stats` 查询端点。 |
 | 2025-12-25 | 前端 ECharts 集成（Phase 8）：ChartPanel.vue 组件封装 ECharts，analyze.vue 支持 VizSpec 转 ECharts 配置（bar/line/pie），BIVizSpec/BIAnalyzeResponse 类型定义完整。 |
 | 2025-12-26 | 主表选择功能：后端新增 `GET /data-chat/tables/{datasource_id}` 获取表列表，`AnalyzeRequest`/`DataChatRequest` 增加 `primaryTables` 参数，Schema Linker 新增 `link_with_primary_tables()` 方法优先使用指定主表并自动关联相关表。前端 analyze.vue 新增主表多选下拉框。 |
 | 2025-12-26 | 增强SQL语义理解准确度：Schema Prompt增加数据过滤提示，明确`bio_classification.type`字段用于区分植物分类/动物分类/大型真菌，`clazz`字段区分鸟纲/哺乳纲/硬骨鱼纲等动物纲。查询"植物"自动添加`type='植物分类'`，查询"鸟类"自动添加`type='动物分类' AND clazz='鸟纲'`。 |
 | 2026-01-01 | 新增升级计划文档 `docs/BIO_AI_SERVICE_UPGRADE_PLAN.md`：参考 Open Notebook 的 API-first、运行时配置/健康自检、异步任务、迁移与多 Provider 抽象等工程化模式，制定 bio-ai-service 分阶段升级实施方案。 |
 | 2026-01-01 | 更新升级计划文档 `docs/BIO_AI_SERVICE_UPGRADE_PLAN.md`：新增 Phase 8 UI/UX 升级路线，参考 Open Notebook 的工作台（三栏）布局、引用区、任务进度区、连接状态守卫与错误边界等交互体验，并与 `docs/FRONTEND_PLAN.md` 对齐。 |
 | 2026-01-02 | 完成 Phase 0 基线与风险控制：新增升级验收清单 `docs/PHASE0_ACCEPTANCE_CHECKLIST.md`，并补充关键 API 契约测试 `tests/test_phase0_contracts.py`（health/metrics/auth/tenant），本地 `pytest -q` 可通过。 |
 | 2026-01-02 | 完成 Phase 1 运行时配置与组件状态闭环：新增 `/ai-api/v1/config` 端点（返回版本/构建信息/feature flags/依赖健康状态），新增 `/health/live` 和 `/health/ready` Kubernetes 探针端点，新增 `app/core/health_checker.py` 依赖健康检查模块（Redis/MySQL/Qdrant/Java API），更新 `docs/DEPLOYMENT.md` 配置文档，新增 `tests/test_phase1_contracts.py` 契约测试。 |
 | 2026-01-02 | 完成 Phase 2 统一后台任务系统：新增 `bio_ai_job` 持久化 Job 表（自动 best-effort 创建），新增 `/ai-api/v1/jobs` Job API（创建/查询/取消/重试），新增 `app/core/job_queue.py` 后台 Worker（并发执行+失败重试），文档异步处理接口 `/knowledge-bases/{kb_id}/documents/async` 切换为返回 `job_id`（兼容返回 `task_id`），新增 `tests/test_phase2_contracts.py` 契约测试，本地 `pytest -q` 可通过。 |
 | 2026-01-02 | 完成 Phase 3 模型网关与多 Provider 抽象：新增 `app/core/model_gateway.py` 统一入口（chat completion/stream/embeddings），对接 `ModelRouter` 路由与 fallback 策略；通过 feature flag `enable_model_routing` 控制 `get_llm_manager()` 切换为网关实现（不改业务调用点）；新增 `tests/test_phase3_contracts.py` 契约测试，本地 `pytest -q` 可通过。 |
 | 2026-01-02 | 完成 Phase 4 知识库与检索质量升级：chunking 按文档类型差异化（PDF/Word/Excel），向量 payload 强制写入 `tenant_id/kb_id/doc_id/chunk_id` 并在检索中强制 tenant 隔离，RAG sources 返回结构化引用字段（包含 `start_char/end_char`），上传同名同内容文件自动去重复用文档；新增 `tests/test_phase4_contracts.py` 契约测试，本地 `pytest -q` 可通过。 |
 | 2026-01-02 | 修复 Data Talk 无法获取数据库 Schema：当 bio-ai-service 运行在 Docker 中且数据源 host 配置为 localhost/127.0.0.1/0.0.0.0 时，自动归一化为 host.docker.internal，避免容器内连接宿主机 MySQL 失败；本地 `pytest -q` 可通过。 |
 | 2026-01-25 | 新增 Text2SQL 升级计划文档 `docs/TEXT2SQL_UPGRADE_PLAN.md`：按“准确度优先、再安全加固”的顺序拆解改造阶段（统一 pipeline、提升 schema context、结构化输出与修复循环、评测集/基准、权限注入与回退策略加固）。 |
| 2026-01-25 | 完成 Text2SQL Phase A 准确度升级：(A1) 新增 `app/text2sql/pipeline.py` 统一 Text2SQL 执行流程（schema linking → SQL generation → validation → permission injection → execution → repair loop），重构 `/data-chat/query`、`/data-chat/analyze` API 和 `SQLQueryTool` 使用新 Pipeline，修复 `data_chat_bi.py` 使用 `inject_dept_filter_safe` 并添加 tenant filter 注入；(A2) 增强 Schema Linker 评分：系统表惩罚、有数据表加分、空表惩罚；(A3) Pipeline 内置修复循环处理 schema 相关错误；(A4) 新增评测集 `tests/fixtures/text2sql_eval_cases.json`（15个用例）和评测运行器 `tests/test_text2sql_eval.py`；本地 `pytest -q` 可通过（55 tests）。 |
| 2026-01-25 | 完成 Text2SQL Phase B 安全加固：(B1) 升级 `SQLRewriter` 支持复杂 SQL（UNION/CTE/子查询）的权限注入，新增 `_inject_dept_filter_all_selects`、`_inject_tenant_filter_all_selects`、`_collect_tables_from_select` 方法实现每个 SELECT 独立注入；(B2) 新增 `permission_fallback_mode` 配置项（admin/deny/skip_dept_only），新增 `get_dept_permission_with_fallback` 方法处理权限服务不可用场景；(B3) 增强 `SQLValidator` 新增 `SUSPICIOUS_FUNCTIONS` 列表和 `_check_suspicious_functions` AST 检测方法，拒绝 SLEEP/BENCHMARK/LOAD_FILE 等危险函数；新增 B1/B3 测试用例；本地 `pytest -q` 可通过。 |
| 2026-01-25 | 修复 BI 分析数据返回不完整问题：将 `sql_max_rows` 从 200 增大至 1000 以支持完整数据返回；修复前端 CSV 导出功能（修正 `bioAiRequest` blob 响应处理、修正 API 字段名为 `datasource_id`）；增强 `ChartPanel` 组件：新增图表类型切换（柱状图/折线图/饼图/环形图/面积图/散点图）、6种配色方案（默认蓝/森林绿/海洋蓝/日落橙/紫罗兰/多彩）、4级字体大小调整、图表尺寸调整滑块（200-800px）、多格式导出（PNG/JPEG/SVG）、默认隐藏图表标题。 |
| 2026-01-25 | 修复 CSV 导出按钮无法下载问题：后端 `BIOutput`/`SQLPlan` 模型新增 camelCase 别名（`sqlPlan`/`generatedSql`/`rewrittenSql`/`permissionApplied`），`CommonResult` 序列化默认使用别名；前端 CSV 导出现已正常工作，支持下载查询结果。 |
| 2026-01-25 | 修复植物监测查询返回全 0 问题：Schema Linker 新增植物监测数据提示，指导 LLM 使用 `plant_name_cn`（中文名）而非 `plant_name_lat`（拉丁名，数据库中为空）进行物种统计；新增 `type=1/2/3` 分别对应乔木层/灌木层/草本层的说明；确保物种丰富度统计使用 `COUNT(DISTINCT plant_name_cn)`。 |
| 2026-01-25 | 增强 BI 图表交互功能：`ChartPanel` 组件新增 X/Y 轴列选择器（支持用户手动调整图表坐标轴，解决 AI 选择错误列的问题，如香农威纳指数未正确绘制）；图表下方新增 AI 生成提示"图表由AI生成，注意辨识准确度"；坐标轴选择器仅在非饼图类型时显示；用户切换坐标轴后图表自动更新。 |
| 2026-02-09 | 新增 AI 服务改进与优化计划 `docs/AI_SERVICE_IMPROVEMENT_PLAN.md`：全面审查现有架构与代码，对比 2025-2026 年 AI 领域最新发展（LangGraph v1、Structured Output、Agentic RAG、MCP 协议、Hybrid Search），评估 PandaAI 集成可行性（结论：不建议引入，但借鉴其 Semantic Data Layer 概念），制定 8 阶段改进路线（依赖升级→结构化输出→RAG质量→语义层→Agent架构→评测框架→工作流现代化→MCP支持）。 |
| 2026-02-09 | **Phase A 依赖现代化**：移除死依赖 `langchain==0.1.0`、`langchain-community==0.0.10`、`llama-index==0.9.30`（代码中无任何 import）；升级 `openai` 1.7→≥1.50、`httpx` 0.26→≥0.28、`qdrant-client` ≥1.7→≥1.12、`pydantic` 2.5→≥2.9、`tenacity` 8.2→≥9.0、`sqlalchemy` 2.0.23→≥2.0.36；去重 httpx 和 tenacity（原 requirements.txt 各列了两次）；全量测试 279 passed 无回归。 |
| 2026-02-09 | **Phase B 结构化输出**：LLM 层新增 `response_format` 参数贯穿 `BaseLLM.generate()` → `LLMManager.generate_with_fallback()` → `GatewayLLMManager` → `ModelGateway.chat_completion()`；`SQLGenerator` 新增 `_generate_structured()` 方法，使用 JSON Schema（`sql_generation` schema: thinking/sql/explanation/confidence/unsupported_reason）→ json_object → 自由文本三级回退；`ResultInterpreter` 新增 `interpret_structured()` 返回 `InterpretationResult`（summary/insights/viz_suggestion/followup_questions）；新增 `enable_structured_output` feature flag；新增 `tests/test_phase_b_structured_output.py`（21 tests passed）。 |
| 2026-02-09 | **Phase C RAG 质量升级**：新增 `app/rag/reranker.py` 模块，包含 `BM25Index`（基于 jieba 分词 + rank-bm25）、`reciprocal_rank_fusion()` RRF 算法、`HybridRetriever` 混合检索器；`RAGRetriever` 新增 `_retrieve_hybrid()` 方法支持 BM25+Vector 混合检索并自动回退；`RetrievedContext` 新增 `retrieval_method` 字段；新增 `search_hybrid` feature flag；新增 `rank-bm25>=0.2.2` 依赖；新增 `tests/test_phase_c_rag_quality.py`（19 tests passed）；全量核心模块测试 176 passed 无回归。 |
| 2026-02-10 | **Phase D Agent 架构**：新增 `app/agent/` 模块，实现工具调用 Agent 架构。`tools.py` 包含 `ToolRegistry`、`ToolDefinition`（OpenAI function-calling schema）、5 个内置工具（`search_knowledge_base`、`query_database`、`analyze_data`、`list_datasources`、`list_knowledge_bases`）；`agent_loop.py` 实现 ReAct 模式 Agent 循环，支持多轮工具调用、JSON 工具调用解析、最大迭代限制和租户隔离；新增 `app/api/v1/agent.py` 提供 `/agent/chat`（支持流式 SSE）和 `/agent/tools` 端点；新增 `tests/test_phase_d_agent.py`（27 tests passed）。 |
| 2026-02-10 | **Phase E 语义数据层**：新增 `app/text2sql/semantic_layer.py` 模块，实现 per-datasource YAML 语义层定义（`SemanticLayerDef`、`TableSemantic`、`ColumnSemantic`、`RelationshipDef`），支持 YAML 序列化/反序列化、`to_prompt()` 生成 LLM 提示、`auto_generate_semantic_layer()` 从 DB schema 自动生成初始定义；MySQL 持久化（`bio_ai_semantic_layer` 表，upsert）；`SchemaLinker` 新增 `to_prompt_with_semantic()` 方法集成语义层到 SQL 生成提示；新增 `app/api/v1/semantic_layer.py` 提供 CRUD + 自动生成 API；新增 `tests/test_phase_e_semantic_layer.py`（15 tests passed）。 |
| 2026-02-10 | **Phase F 评测框架**：扩展 Text2SQL 评测集从 15→55 个用例（`tests/fixtures/text2sql_eval_cases_v2.json`），覆盖 8 个类别（count/list/aggregation/ranking/join/filter/statistics/unsupported）和 3 个难度级别；新增 `tests/eval/rag_eval.py` RAG 评测框架，实现 RAGAS 启发式指标（faithfulness/answer_relevancy/context_precision/context_recall/keyword_coverage/source_accuracy）；新增 `tests/eval/eval_runner.py` 统一评测运行器，支持 Text2SQL/RAG/Agent 三维评测、JSON 报告导出和汇总打印；新增 `tests/test_phase_f_eval_framework.py`（25 tests passed）；Phase D-F 全量测试 67 passed。 |
| 2026-02-25 | **Phase 2 弹性与性能**：(2.1) `RateLimitMiddleware` 从内存 `defaultdict` 迁移到 Redis 滑动窗口（`ZADD`/`ZRANGEBYSCORE`），支持多实例共享限流，Redis 不可用时自动回退内存；Key 格式 `ratelimit:{tenant_id}:{user_id}`。(2.2) `PermissionService` 复用 `JavaApiClient`（连接池+熔断器），移除每次请求创建 `httpx.AsyncClient` 的开销。(2.3) `BaseEmbedder` 新增 `embed_text_async()`/`embed_texts_async()` 通过 `asyncio.to_thread()` 避免嵌入计算阻塞事件循环。(2.4) 新增 `app/core/cache.py` — `TenantCache` 租户隔离 Redis 缓存层，支持 namespace/TTL/模式失效，Redis 不可用时透明降级。(2.5) 新增 `collect_pool_stats()` 将 SQLAlchemy 连接池指标（size/checkedin/checkedout/overflow）导出到 Prometheus Gauge。(2.6) `RAGChain._build_messages()` 新增 Qdrant 优雅降级：检索失败时记录 `qdrant_fallback_total` 指标（按 reason 分类），回退到 LLM-only 模式。(2.7) 新增 `RequestTimeoutMiddleware`（默认 60s，流式端点 180s），超时返回 504。(2.8) 新增 `app/core/token_budget.py` — LLM Token 用量追踪（`bio_ai_token_usage` 表，按 tenant/date/model 聚合）+ 预算检查 + `GET /usage/summary` API；`ModelGateway.chat_completion()` 每次调用后自动记录用量。**前端**：新增 Token 用量统计仪表盘（`src/views/ai/usage/index.vue`），展示今日/本月用量、预算状态、使用进度条；API 服务（`src/api/bio-ai/tokenUsage.ts`）；路由配置（`/ai/usage`）；菜单 SQL（`sql/BioAI/05_token_usage_menu.sql`）。新增 `tests/test_phase2_resilience.py`（41 tests passed）。 |
| 2026-02-25 | **知识库搜索修复**：修复知识库搜索和RAG对话无法引用知识库内容的问题。根本原因是 Qdrant 容器重启后向量集合丢失但文档状态仍显示 completed。新增 `CollectionMissingError` 异常类（`vector_store.py`）；`KnowledgeService.search()` 和 `RAGRetriever._retrieve_vector()` 捕获该异常后自动触发 `reprocess_all_documents()` 重建向量索引；修复 `docker-compose.prod.yml` 中 MySQL 密码和数据库名配置错误（`145780`→`123456`，`ruoyi_vue_pro`→`ruoyi-vue-pro`）。 |
| 2026-02-26 | **Phase 4 架构演进（完整）**：(4.1) 新增 `pyproject.toml` 现代化依赖管理，保留 `requirements.txt` 作为自动生成回退，含 `[project.optional-dependencies]` test/dev 分组、ruff/mypy 配置；(4.2) 新增 `EmbedderFactory` 多模型嵌入支持（`app/knowledge/embedder.py`），支持 `mock`/`openai:<model>`/`remote:<url>\|<model>`/本地 SentenceTransformer 四种模型标识，知识库可配置独立嵌入模型（`embedding_model` 列），`KnowledgeService.process_document()` 使用 per-KB 嵌入模型；(4.3) 新增 `ConversationMemory`（`app/services/conversation_memory.py`），替换 `chain.py`/`agent_loop.py` 中硬编码的 `history[-6:]`，实现滑动窗口+LLM摘要+token预算感知的对话记忆管理；(4.4) 新增工作流模板市场（`app/workflow/marketplace.py`），`export_workflow()` 导出 tenant-agnostic 的 JSON bundle，`import_workflow()` 导入为 DRAFT 工作流，`validate_bundle()` 校验格式；新增 `GET /workflow/templates/{id}/export`、`POST /workflow/templates/import` API 端点；(4.5) 异步任务队列已存在；(4.6) 新增 WebSocket 实时推送（`app/api/v1/ws.py`）；(4.7) 新增 `FieldCipher` AES-256-GCM 加密（`app/core/crypto.py`），API Key 透明加解密，支持密钥轮换；(4.8) 新增 OpenTelemetry 集成（`app/core/telemetry.py`），可选 OTLP/Console 导出器，自动 instrument FastAPI/httpx/SQLAlchemy，`OTEL_ENABLED=true` 激活，无 SDK 时透明降级为 NoOp；新增 `enable_otel` feature flag；新增 `tests/test_phase4_arch.py`（79 tests passed）。 |
| 2026-02-26 | **Phase 4 前端**：新增工作流模板市场页面（`src/views/bio-ai/workflow/marketplace.vue`），支持浏览模板、JSON 导出（复制/下载）、JSON 导入（粘贴/文件上传）；新增任务监控页面（`src/views/bio-ai/workflow/jobs.vue`），展示异步任务列表、状态筛选、进度条、取消/重试操作；新增 WebSocket composable（`src/composables/useBioAiWebSocket.ts`），自动连接/重连/心跳，订阅 `job:<id>`/`agent:<session>` 频道，任务完成/失败时弹出 `ElNotification`；更新 `src/api/bio-ai/workflow.ts` 新增 `exportTemplate()`/`importTemplate()`/`getJobList()`/`getJob()`/`cancelJob()`/`retryJob()` API；工作流列表页新增「模板市场」「任务监控」导航按钮；路由注册（`remaining.ts`）；菜单 SQL（`sql/BioAI/07_phase4_frontend_menu.sql`）。`vite build` 通过，`vue-tsc` 零新增错误。 |
| 2026-02-26 | **工作流示例模板**：新增 `app/workflow/examples.py`，提供 3 个开箱即用的工作流示例：(1) **简单问答** — 基础 LLM 问答流程（Start→LLM→End），演示最简工作流结构；(2) **知识库搜索** — 搜索知识库→条件判断→总结/无结果提示，演示 TOOL 节点和 CONDITION 分支；(3) **数据分析** — 数据库查询→结果解读→人工审核，演示 TOOL/LLM/HUMAN 节点组合。新增 API 端点：`GET /workflow/examples/list` 列出示例、`GET /workflow/examples/default` 获取默认示例（简单问答）、`POST /workflow/examples/{id}/create` 从示例创建工作流。所有示例可导出为 marketplace bundle 用于分享。新增 `tests/test_workflow_examples.py`（31 tests passed）。 |
| 2026-02-24 | **Phase 1 基础重构**：(1.1) 拆分 `db_service.py` 为 10 个领域 Repository（`api_key_repo`/`model_config_repo`/`conversation_repo`/`knowledge_repo`/`datasource_repo`/`query_history_repo`/`audit_repo`/`job_repo`/`workflow_repo`/`report_repo`），统一 `BaseRepository` 管理 SQLAlchemy engine/session；(1.2) 新增 12 个 SQLAlchemy ORM 模型（`app/models/db/`），含 `TenantMixin`/`TimestampMixin` 基类；(1.3) 新增 `app/core/db_tenant_filter.py` 通过 SQLAlchemy `do_orm_execute` 事件监听器自动注入 `tenant_id` 过滤（类似 MyBatis Plus TenantInterceptor）；(1.5) 修复 `db_service.py`/`audit.py` 中所有 bare `except:` 为 `except Exception as e` 并记录日志；(1.6) 集成 Alembic 数据库迁移（`alembic/`），含初始迁移覆盖所有 `bio_ai_*` 表；(1.7) `WorkflowEngine` 工作流定义持久化到 DB（通过 `WorkflowRepository`，保留内存缓存+DB 降级回退）；(1.8) `AnalysisService` 分析报告持久化到 DB（通过 `ReportRepository`，保留内存缓存+DB 降级回退）；新增 `tests/test_phase1_refactor.py`（47 tests passed），全量测试无回归。 |

## License


