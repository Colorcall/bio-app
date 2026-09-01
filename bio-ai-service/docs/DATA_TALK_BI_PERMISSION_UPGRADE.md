# DataTalk 升级方案（对话式 BI + Text2SQL 行级权限）

> **参考来源**：本方案借鉴 [DB-GPT](https://github.com/eosphoros-ai/DB-GPT) 的核心优势（GBI、AWEL、SMMF、Schema Linking、RAG）并适配到 bio-ai-service 现有架构。

## 1. 背景与目标

本次升级目标是将当前 DataTalk（Text2SQL + 结果解释）能力升级为"像 BI 的对话分析"（图表/指标/报告），并在直连业务库 MySQL 的前提下，**强制接入现有数据权限体系**（多租户 + 部门/组织行级权限），确保数据安全与合规。

### 1.1 核心目标（按优先级）
1. **对话式 BI 输出（GBI 思路）**：
   - 从"返回 SQL + 表格"升级为"分析意图 + 指标维度 + 图表建议（GPT-Vis 协议）+ 洞察总结 + 报告草稿"。
   - 参考 DB-GPT 的 `ChatDashboardScene`：Text2SQL → 执行 → 可视化规范 → 业务洞察。
2. **行级数据权限（Row-level）强制执行**：
   - 在每个租户内，按"本部门 + 子部门"范围过滤；管理员"全数据可见"但仍限定在本租户。
   - 权限注入基于 SQL AST 改写（`sqlglot`），不依赖 Prompt。
3. **模型策略可演进（SMMF 思路）**：
   - 短期优先接入 DeepSeek/Qwen API；中期预留本地模型接入。
   - 参考 DB-GPT 的 SMMF（Service-oriented Multi-model Management Framework）：统一接口 + 路由 + 降级。
4. **工作流化执行链路（AWEL 思路）**：
   - 将"Schema → Text2SQL → 权限注入 → 执行 → BI 输出"编排为 DAG 节点，可插拔、可扩展。
   - 复用现有 `app/workflow/engine.py`（已具备 DAG/LLM/Tool 节点）。
5. **可观测性与可回滚**：
   - 可量化成功率、耗时、失败原因；支持灰度/回滚。

### 1.2 约束与假设
- **数据源**：bio-ai-service 直连业务库 MySQL 执行 SQL（只读优先）。
- **多租户默认**：所有请求携带 `tenant-id`，并保证所有权限计算与执行都限定在该租户内。
- **部门表结构参考**：`system_dept`（含 `id`, `parent_id`, `tenant_id` 等），部门层级可用于“本部门 + 子部门”范围展开。
- **业务表权限列习惯**：业务表主要使用 `dept_id` 字段作为数据归属部门。

---

## 2. 现状梳理（当前能力）

### 2.1 当前 DataTalk 能力
- Text2SQL：根据自然语言生成 SQL。
- SQL 校验：通过 SQLValidator 做安全校验。
- 执行：使用 SQLAlchemy engine 直连执行并返回结果；支持导出 CSV。
- 解释与推荐追问：基于 LLM 对结果进行解释并生成 follow-up。

### 2.1.1 已有基础设施（与升级强相关）
- **统一入口与路由**：FastAPI 入口在 `app/main.py`，统一前缀为 `/ai-api/v1`；数据对话路由为 `/ai-api/v1/data-chat/*`。
- **鉴权与多租户上下文**：
  - 鉴权在 `app/core/auth.py`：从 Redis 读取 Java OAuth2 token（`oauth2_access_token:{token}`），解析出 `user_id`/`tenant_id`。
  - 多租户中间件在 `app/core/tenant.py`：优先从 token 写入 `TenantContext`，其次从 header `tenant-id`，默认租户为 `1`。
- **监控与中间件**：已存在 RequestLogging、RateLimit、中间件与 metrics 路由（`app/core/metrics.py`）。
- **工作流能力（可复用做“BI 分析 Flow”）**：已存在工作流引擎 `app/workflow/engine.py`（DAG、条件分支、并行、人工确认、LLM/Tool 节点）。
- **分析/报告能力（可复用做“对话式 BI 输出”）**：已存在分析与报告 API（`app/api/v1/analysis.py`），包括 quick analysis、metrics、report create/execute/html。

### 2.2 当前主要缺口
- **缺口 A：缺少 BI 结构化输出**（图表/指标/报告），前端只能表格展示。
- **缺口 B：缺少强制行级数据权限**（Row-level）。当前只做了 SQL 安全校验，未注入部门范围过滤。
- **缺口 C：缺少"工作流化/可插拔"执行链路**，业务逻辑逐渐堆在 API 层。
- **缺口 D：缺少系统化可观测与审计**（成功率、耗时、失败分类、SQL 审计）。
- **缺口 E：缺少 Schema Linking**（DB-GPT 核心优势）。当前全量 schema 喂给 LLM，对大库效率低、准确率下降。
- **缺口 F：缺少统一模型路由与降级**（SMMF 思路）。当前 LLM 调用未按任务类型路由，失败无降级。

---

## 3. 总体架构设计

### 3.1 两条主线
- **主线 1：对话式 BI**：新增“分析型输出模型”与二阶段生成（SQL → BI 总结/图表/报告）。
- **主线 2：权限强制执行**：在执行前基于 Java 权威权限体系获取 `deptIds`，并在 Python 侧对 SQL 做 AST 注入：`dept_id IN (deptIds)`。

### 3.2 关键设计原则
- **权限不靠 Prompt**：权限必须通过执行前的策略注入与二次校验强制生效。
- **Java 权威、Python 执行**：
  - Java 提供“用户在租户内可访问部门集合（含子部门）”与（可选）“表级规则配置”。
  - Python 负责 SQL AST 改写与执行。
- **管理员全可见**：
  - `isAdmin=true` → 不注入部门过滤（但仍限定在本租户；依赖数据源本身的数据隔离或租户字段策略）。

### 3.3 与现有代码的落点（避免“另起炉灶”）
- **DataTalk 入口**：现有 Text2SQL 执行链路在 `app/api/v1/data_chat.py`：
  - `POST /ai-api/v1/data-chat/query`：自然语言 → SQL → 校验 → 执行 → 解释/追问
  - `POST /ai-api/v1/data-chat/execute-sql`：直接执行 SQL（仅 SELECT）
  - `POST /ai-api/v1/data-chat/export-csv`：导出 CSV
- **结果执行与限制**：
  - `SQLValidator` 已具备“只允许 SELECT、禁止 DDL/DML、危险关键字/注入特征检测、自动补 LIMIT”。
  - `SQLExecutor` 已具备“MySQL max_execution_time 超时设置、最大行数截断（max_rows）、结果转 CSV/Markdown”。
- **工作流承载 BI**：升级后的“对话式 BI”建议优先复用 `app/workflow`，将 “SQL 生成/校验/权限注入/执行/图表与洞察生成” 以 DAG 节点编排，避免把复杂逻辑继续堆在单个 API 内。

---

## 4. 接口与数据结构设计

### 4.1 Java → Python：数据权限范围接口（必做）

#### 4.1.1 接口定义
- **GET** `/bio-ai/data-permission/dept-ids`

#### 4.1.2 入参
- `datasourceId`：数据源 ID（可选；预留按数据源差异化规则）
- `includeChild`：是否包含子部门（固定 `true`）

#### 4.1.3 出参（建议）
```json
{
  "tenantId": 1,
  "userId": 100,
  "deptId": 10,
  "deptIds": [10, 11, 12, 13],
  "isAdmin": false
}
```

#### 4.1.4 权威计算逻辑
- 基于当前登录用户（token）与 `tenantId`：
  - 计算用户在租户内可访问的部门集合（含子部门）。
  - 管理员返回 `isAdmin=true`。

> 注：部门树的展开基于 `system_dept` 的 `parent_id`；字段类型 BIGINT。

---

### 4.2 Python：对话式 BI 输出模型（建议新增接口）

#### 4.2.1 新增接口（建议，不破坏现有）
- **POST** `/data-chat/analyze`

> 说明：虽然新增接口在 DataTalk 下更直观，但当前工程已存在 `analysis.py` 的报告/分析能力。
> 推荐落地方式：
> 1) `POST /ai-api/v1/data-chat/analyze`：偏“对话式 BI”，面向交互式分析（图表/洞察/追问）。
> 2) `POST /ai-api/v1/analysis/*`：偏“报告型 BI”，面向沉淀报告（HTML/Markdown）。
> 两者可共用同一套底层“SQL → 执行 → 洞察/图表生成”服务层。

#### 4.2.2 请求（示例）
- `question`
- `datasourceId`
- `showSql`（可选）
- `mode`：`"fast" | "accurate"`（预留）

#### 4.2.3 响应（建议结构）
```json
{
  "query": "近三年每个科新增物种数趋势",
  "semantic": {
    "intent": "trend",
    "dimensions": ["family"],
    "metrics": ["new_species_count"],
    "filters": [],
    "timeRange": {"from": "2023-01-01", "to": "2025-12-31"}
  },
  "sqlPlan": {
    "generatedSql": "...",
    "safeSql": "...",
    "limit": 200,
    "explainSummary": "按年份与科分组统计新增物种数"
  },
  "data": {
    "columns": ["year", "family", "cnt"],
    "rows": [[2023, "xxx", 10]]
  },
  "viz": {
    "type": "line",
    "x": "year",
    "y": "cnt",
    "series": "family",
    "title": "近三年各科新增物种趋势",
    "unit": "种"
  },
  "insights": ["2024 年整体增长明显", "..."],
  "reportDraft": "# 分析结论\n...",
  "followups": ["按属查看 Top10", "..."],
  "meta": {
    "tenantId": 1,
    "datasourceId": 2,
    "model": "deepseek",
    "latencyMs": 1234
  }
}
```

---

## 5. 行级权限（dept_id）SQL 注入方案（关键）

### 5.1 总流程
1. LLM 生成 SQL（不可信）
2. `SQLValidator` 初步校验（禁止 DDL/DML/危险函数等）
3. 调用 Java `/bio-ai/data-permission/dept-ids` 获取 `deptIds` 与 `isAdmin`
4. Python 使用 SQL AST 解析/改写：对所有涉及表注入 `dept_id IN (deptIds)`
5. 二次 `SQLValidator` 校验（确保改写结果仍安全）
6. 强制附加策略：LIMIT、超时
7. 执行并记录审计

### 5.1.1 与现有 DataTalk 端点的集成点
- 在 `data_chat.py` 中，以下三条路径都必须统一接入权限注入：
  - `POST /data-chat/query`
  - `POST /data-chat/execute-sql`
  - `POST /data-chat/export-csv`
- 其中 `execute-sql` 与 `export-csv` 当前已是“校验 → 确保 engine → 执行”，改造点最清晰：
  - `validator.validate_and_sanitize()` 之后、`executor.execute()` 之前插入“权限注入 + 二次校验”。

### 5.2 AST 改写要求
- 必须使用 AST 级改写，不允许字符串拼接 WHERE。
- MySQL 方言支持：推荐 `sqlglot`。
- 覆盖范围：
  - 单表 SELECT
  - JOIN
  - 子查询
  - UNION/UNION ALL

### 5.3 注入规则
- `isAdmin=true`：不注入 dept 过滤。
- `isAdmin=false`：
  - 默认对所有业务表注入：`<alias>.dept_id IN (<deptIds>)`
  - 若表不包含 dept_id：
    - 推荐策略：执行前基于 schema 判断字段是否存在；若不存在则拒绝执行并提示需要配置规则。

### 5.3.1 dept_id 类型与字面量
- `system_dept.id` 为 `BIGINT`。
- 权限注入时 `deptIds` 应按整数处理，避免将数字当字符串导致索引失效或隐式转换。

### 5.4 多租户限定
- 由于管理员“全数据可见但限定本租户内”，建议采取以下之一（按优先级）：
  1. 业务库每张表均带 `tenant_id`，并在 SQL 注入阶段同时注入 `tenant_id = <tenantId>`（最安全）。
  2. 数据库按租户物理隔离（不同库/不同 schema/不同数据源）。
  3. 若业务表无 tenant_id 且库混租户：必须补齐 tenant 过滤策略，否则管理员全可见会跨租户。

> 注：本项目“多租户默认”，建议优先确保业务表具备 tenant_id 或数据源按租户隔离。

---

## 6. 对话式 BI：实现方案（两阶段生成 + Schema Linking）

### 6.0 Schema Linking（DB-GPT 核心优势，推荐引入）
> 参考 DB-GPT 的 `RDBMSConnector` + schema-aware prompting

**问题**：大库（100+ 表）全量 schema 喂给 LLM 会导致：
- Token 超限 / 成本高
- 噪音过多、准确率下降

**解决方案**：Schema Linking（只选相关表/字段）
1. **关键词匹配**：从问题中提取关键词，匹配表名/字段名/注释
2. **Embedding 相似度**：将问题与表/字段描述做向量相似度匹配
3. **业务同义词表**：维护中文别名（如"物种" → `species` 表，"科" → `family` 字段）
4. **Top-K 筛选**：只将最相关的 5-10 张表 + 核心字段喂给 LLM

**建议落地位置**：
- `app/text2sql/schema_linker.py`（新增）
- 复用现有 `app/datasource/connection_manager.py` 的 schema 缓存

### 6.1 阶段 A：生成 SQL（+ Schema Linking）
- 先做 Schema Linking，筛选相关表/字段
- 基于筛选后的轻量 schema 生成 SQL
- 优先选择更强模型（DeepSeek/Qwen）

### 6.2 阶段 B：生成 BI 输出（图表/洞察/报告）
> 参考 DB-GPT 的 `ChatDashboardScene` + GPT-Vis 协议

输入：
- 问题
- safeSql
- columns + sample rows（截断）
- 业务口径提示（如单位、时间字段）

输出（GPT-Vis 协议风格）：
- `semantic`：意图、维度、指标、时间范围
- `viz`：图表规范（见下方详细结构）
- `insights`：要点结论（3-5 条）
- `reportDraft`：markdown 报告草稿
- `followups`：追问建议

**`viz` 字段规范（GPT-Vis 协议）**：
```json
{
  "chartType": "line|bar|pie|scatter|table|kpi|area",
  "title": "图表标题",
  "xField": "x轴字段名",
  "yField": "y轴字段名",
  "seriesField": "系列字段（可选）",
  "colorField": "颜色字段（可选）",
  "aggregation": "sum|avg|count|max|min",
  "unit": "单位（如：种、万元）",
  "sortOrder": "desc|asc|none"
}
```

### 6.3 前端展示建议
- 表格作为兜底（chartType = "table"）
- 图表渲染（ECharts）：根据 `viz.chartType` 动态渲染
- 报告草稿：Markdown 渲染 + 一键复制/导出
- 洞察高亮：insights 以卡片形式展示

### 6.4 与现有 Analysis/Report 体系的结合方式（建议）
- 当前已存在 `analysis.py`：
  - quick analysis（直接回答问题）
  - metrics（计算香农指数等）
  - reports（create/execute/html）
- 建议将“对话式 BI”定位为 `data_chat` 的交互能力，将“报告沉淀”定位为 `analysis` 的长期资产：
  - `data_chat/analyze`：交互式图表 + 洞察 + 追问
  - `analysis/reports/*`：结构化报告（HTML/Markdown），支持复用 `data_chat/analyze` 的中间产物（SQL 与数据摘要）

---

## 7. 模型策略（SMMF 思路：DeepSeek/Qwen API 优先 + 预留本地模型）

> 参考 DB-GPT 的 SMMF（Service-oriented Multi-model Management Framework）

### 7.1 短期（API 优先）
| 任务类型 | 推荐模型 | 备选模型 | 说明 |
|---------|---------|---------|------|
| `text2sql` | DeepSeek-V3 / Qwen-Max | GPT-4o | 需要强逻辑推理 |
| `insight` | DeepSeek-Chat / Qwen-Plus | GPT-3.5 | 性价比优先 |
| `viz_spec` | Qwen-Plus | DeepSeek-Chat | 结构化输出 |
| `followup` | Qwen-Turbo | DeepSeek-Chat | 速度优先 |

### 7.2 中期（SMMF-like 适配层）
> 参考 DB-GPT 的 `ModelController` + `WorkerManager` + `LLMModelAdapter`

**统一接口设计**：
```python
class LLMClient:
    async def generate(
        self,
        task_type: str,       # text2sql | insight | viz_spec | followup
        messages: list,
        temperature: float = 0.7,
        max_tokens: int = 2048,
        fallback: bool = True  # 是否启用降级
    ) -> LLMResponse
```

**路由与降级策略**：
1. **按任务类型路由**：配置 `task_type → model_name` 映射
2. **失败降级**：主模型失败 → 备选模型重试
3. **超时降级**：超时 → 仅返回 SQL / 仅返回表格
4. **成本控制**：按租户/用户设置 token 配额

**建议落地位置**：
- 扩展现有 `app/rag/llm.py` 的 `LLMManager`
- 新增 `app/core/model_router.py`（任务路由配置）

### 7.3 长期（本地模型接入）
- 通过 Ollama / vLLM 接入本地模型
- 复用 SMMF 适配层，只需新增 adapter
- 适用场景：私有化部署、敏感数据、离线环境

---

## 8. 可观测性与审计（建议同步建设）

### 8.1 与现有 Metrics 基础对齐
- 工程已存在 metrics 路由与初始化（见 `app/core/metrics.py` 与 `main.py` 中 `init_metrics()`）。
- 建议新增 DataTalk 相关指标（示例）：
  - `data_chat_requests_total{tenant_id, datasource_id, endpoint}`
  - `data_chat_sql_generation_ms_bucket`
  - `data_chat_sql_execution_ms_bucket`
  - `data_chat_permission_injected_total{is_admin}`
  - `data_chat_blocked_total{reason}`

### 8.1 关键指标
- 请求量、成功率
- LLM 耗时、SQL 生成耗时、SQL 执行耗时
- 权限注入次数、被策略拒绝次数

### 8.2 审计日志建议字段
- `tenant_id`, `user_id`, `datasource_id`
- `question`
- `generated_sql_hash`, `safe_sql_hash`
- `tables`（解析出的表集合）
- `dept_ids_count`
- `latency_ms`（分段）
- `error_type`

---

## 9. 测试计划（必须）

### 9.1 Python 单测：SQL Rewriter（`sql_rewriter.py`）
| 测试场景 | 输入 SQL | 预期输出 |
|---------|---------|---------|
| 单表 SELECT | `SELECT * FROM species` | `SELECT * FROM species WHERE dept_id IN (10,11)` |
| 带别名 | `SELECT * FROM species s` | `SELECT * FROM species s WHERE s.dept_id IN (...)` |
| JOIN | `SELECT * FROM a JOIN b ON a.id=b.a_id` | 两表均注入 dept_id |
| 子查询 | `SELECT * FROM (SELECT * FROM a) t` | 内层子查询注入 |
| UNION | `SELECT * FROM a UNION SELECT * FROM b` | 两个分支均注入 |
| 管理员 | 任意 SQL + isAdmin=true | 原 SQL 不变 |
| 无 dept_id 表 | `SELECT * FROM config` | 拒绝执行或跳过（按配置） |

### 9.2 Python 单测：Schema Linker（`schema_linker.py`）
| 测试场景 | 输入问题 | 预期输出 |
|---------|---------|---------|
| 精确匹配 | "查询所有物种" | 返回 `species` 表 |
| 同义词 | "统计每个科的数量" | 返回含 `family` 字段的表 |
| 模糊匹配 | "近三年新增植物" | 返回 `plant_*` 相关表 |
| Top-K 限制 | 复杂问题 | 最多返回 10 张表 |

### 9.3 集成测试：权限强制执行
| 测试场景 | 预期结果 |
|---------|---------|
| 用户 A（deptIds=[10,11]）查询 | 只返回 dept_id IN (10,11) 的数据 |
| 用户 B（deptIds=[20]）同样问题 | 只返回 dept_id=20 的数据 |
| 管理员查询 | 返回本租户全部数据 |
| 跨租户尝试 | 拒绝或返回空 |
| 直接执行恶意 SQL | 被 SQLValidator 拦截 |

### 9.4 集成测试：BI 输出
| 测试场景 | 预期结果 |
|---------|---------|
| 趋势类问题 | viz.chartType = "line" |
| 占比类问题 | viz.chartType = "pie" |
| 排名类问题 | viz.chartType = "bar" |
| 单值指标 | viz.chartType = "kpi" |
| insights 非空 | 至少返回 1 条洞察 |
| followups 非空 | 至少返回 1 条追问 |

### 9.5 集成测试：模型路由与降级
| 测试场景 | 预期结果 |
|---------|---------|
| 主模型正常 | 使用主模型返回 |
| 主模型超时 | 降级到备选模型 |
| 全部模型失败 | 返回仅 SQL / 仅表格 |

---

## 10. 里程碑与任务拆解（建议执行顺序）

### Milestone 1：权限范围接口（Java）
1. 新增 `/bio-ai/data-permission/dept-ids`
2. 打通用户在租户内可访问部门集合（含子部门）
3. 管理员判定与 `isAdmin` 返回

### Milestone 2：SQL 注入（Python）
1. 引入 `sqlglot` 并实现 AST 改写
2. 在执行链路（查询/导出）中插入权限注入
3. 二次校验 + 强制 LIMIT/超时

### Milestone 2.1：工程内建议新增的 Python 文件落点（对齐现有结构）
| 新增文件 | 职责 | 备注 |
|---------|------|------|
| `app/text2sql/sql_rewriter.py` | SQL AST 改写（dept_id/tenant_id 注入） | 使用 sqlglot |
| `app/text2sql/schema_linker.py` | Schema Linking（表/字段筛选） | 关键词 + embedding |
| `app/services/permission_service.py` | 调用 Java 获取 deptIds/isAdmin | 复用 http_client |
| `app/services/data_chat_service.py` | 封装执行流程（解耦 API 层） | 含 BI 生成逻辑 |
| `app/core/model_router.py` | SMMF-like 模型路由配置 | 任务 → 模型映射 |

**SQL Rewriter 核心实现示例（sqlglot）**：
```python
import sqlglot
from sqlglot import exp

def inject_dept_filter(sql: str, dept_ids: list[int], dialect: str = "mysql") -> str:
    """对所有表注入 dept_id IN (dept_ids) 条件"""
    ast = sqlglot.parse_one(sql, dialect=dialect)
    
    def transformer(node):
        if isinstance(node, exp.Table):
            alias = node.alias or node.name
            condition = exp.In(
                this=exp.Column(this=exp.Identifier(this="dept_id"), table=alias),
                expressions=[exp.Literal.number(d) for d in dept_ids]
            )
            # 将条件注入到 WHERE
            ...
        return node
    
    return ast.transform(transformer).sql(dialect=dialect)
```

### Milestone 3：BI 输出（Python + Frontend）
1. 新增 `/data-chat/analyze`（或扩展现有返回）
2. 二阶段生成：SQL → viz/insights/reportDraft（GPT-Vis 协议）
3. 前端增加图表渲染（ECharts）与报告展示

### Milestone 3.1：AWEL-style 工作流编排（复用现有 workflow）
> 参考 DB-GPT 的 AWEL：DAG + Operator 类型

**工作流节点设计**：
| 节点类型 | 对应 AWEL | 职责 |
|---------|----------|------|
| `TOOL(schema_link)` | MapOperator | Schema Linking，筛选相关表 |
| `LLM(text2sql)` | LLMOperator | 生成 SQL |
| `TOOL(validate)` | MapOperator | SQLValidator 安全校验 |
| `TOOL(permission)` | MapOperator | 权限注入（sql_rewriter） |
| `TOOL(execute)` | MapOperator | SQLExecutor 执行 |
| `LLM(bi_output)` | LLMOperator | 生成 viz/insights/report |
| `CONDITION(admin)` | BranchOperator | 管理员跳过权限注入 |

**DAG 示例**：
```
START → schema_link → text2sql → validate → [admin?] → permission → execute → bi_output → END
                                              ↓ (isAdmin=true)
                                              → execute → bi_output → END
```

- 先以代码内置模板（`app/workflow/templates/data_chat_bi.py`）落地
- 后续开放为可视化配置（复用现有 workflow UI）

### Milestone 4：Schema Linking（Text2SQL 准确率提升）
1. 实现 `schema_linker.py`：关键词匹配 + 业务同义词表
2. 可选：引入 embedding 相似度（复用现有 RAG embedding）
3. 测试：对比全量 schema vs Schema Linking 的 Text2SQL 准确率

### Milestone 5：SMMF-like 模型路由
1. 实现 `model_router.py`：任务类型 → 模型路由
2. 实现降级策略：主模型失败 → 备选模型
3. 测试：模拟模型故障，验证降级行为

### Milestone 6：可观测性与审计
1. 指标 + 结构化日志
2. 审计表（可选）

---

## 11. 风险与回滚策略

### 11.1 风险点与缓解策略
| 风险 | 影响 | 缓解策略 |
|-----|------|---------|
| 部分表无 `dept_id` | 注入导致执行错误 | 维护"豁免表清单"，Schema 判断字段存在性 |
| 业务库混租户且无 `tenant_id` | 管理员跨租户 | 强制要求业务表有 tenant_id 或按租户隔离数据源 |
| SQL 复杂度高（多层子查询） | AST 改写遗漏 | 增强单测覆盖，逐步支持更多 SQL 结构 |
| Schema Linking 召回不准 | Text2SQL 准确率下降 | 保留全量 schema fallback，评估集持续优化 |
| 模型 API 不稳定 | 请求失败率上升 | SMMF 降级策略，仅 SQL / 仅表格兜底 |
| LLM 返回非法 JSON | BI 输出解析失败 | 结构化输出 prompt + JSON schema 校验 |

### 11.2 回滚策略
- **Feature Flag**（环境变量 / 配置中心）：
  - `ENABLE_DEPT_PERMISSION_ENFORCEMENT`：权限注入开关
  - `ENABLE_BI_ANALYZE_RESPONSE`：BI 输出开关
  - `ENABLE_SCHEMA_LINKING`：Schema Linking 开关
  - `ENABLE_MODEL_ROUTING`：模型路由开关
- 发现异常可快速关闭对应功能（仅用于紧急回滚；正常应保持开启）。
- **灰度发布**：按租户灰度，先在测试租户验证，再逐步放量。

---

## 12. 附：部门表（system_dept）字段摘要
- `id` BIGINT：部门 ID
- `parent_id` BIGINT：父部门 ID（用于展开子部门）
- `tenant_id` BIGINT：租户编号

> 部门权限范围"本部门 + 子部门"可以通过部门树递归展开得到。

---

## 13. DB-GPT 借鉴要点总结

本方案借鉴 [DB-GPT](https://github.com/eosphoros-ai/DB-GPT) 的以下核心优势：

| DB-GPT 概念 | 本方案对应落地 |
|------------|---------------|
| **GBI（Generative BI）** | `/data-chat/analyze` + GPT-Vis 协议 + insights/reportDraft |
| **AWEL（工作流）** | 复用 `app/workflow/engine.py`，DAG 编排分析流程 |
| **SMMF（多模型管理）** | `model_router.py` 任务路由 + 降级策略 |
| **Schema Linking** | `schema_linker.py` 关键词 + embedding 筛选相关表 |
| **RDBMSConnector** | 现有 `DatasourceManager` 已具备类似能力 |
| **ChatDashboardScene** | `data_chat_service.py` 两阶段生成 |
| **Privacy & Security** | SQL AST 权限注入 + SQLValidator 安全校验 |

---

## 14. 详细开发步骤指南

### 14.1 Milestone 1：权限范围接口（Java 端）

#### 步骤 1.1：新增 DTO 类
```java
// bio-ai-java/src/main/java/com/bio/ai/dto/DeptPermissionDTO.java
public class DeptPermissionDTO {
    private List<Long> deptIds;      // 用户可访问的部门 ID 列表
    private Boolean isAdmin;          // 是否为管理员
    private Long tenantId;            // 租户 ID
}
```

#### 步骤 1.2：新增权限服务接口
```java
// bio-ai-java/src/main/java/com/bio/ai/service/DataPermissionService.java
public interface DataPermissionService {
    /**
     * 获取用户在指定租户下的部门权限范围
     * @param userId 用户 ID
     * @param tenantId 租户 ID
     * @return 部门权限 DTO
     */
    DeptPermissionDTO getDeptPermission(Long userId, Long tenantId);
}
```

#### 步骤 1.3：实现权限服务
```java
// bio-ai-java/src/main/java/com/bio/ai/service/impl/DataPermissionServiceImpl.java
@Service
public class DataPermissionServiceImpl implements DataPermissionService {
    @Autowired
    private SystemDeptMapper deptMapper;
    @Autowired
    private SystemUserRoleMapper userRoleMapper;
    
    @Override
    public DeptPermissionDTO getDeptPermission(Long userId, Long tenantId) {
        DeptPermissionDTO dto = new DeptPermissionDTO();
        dto.setTenantId(tenantId);
        
        // 1. 判断是否为管理员
        boolean isAdmin = checkIsAdmin(userId, tenantId);
        dto.setIsAdmin(isAdmin);
        
        if (isAdmin) {
            // 管理员返回空列表，后续 Python 端不注入 dept_id 过滤
            dto.setDeptIds(Collections.emptyList());
        } else {
            // 2. 获取用户所属部门
            Long userDeptId = getUserDeptId(userId);
            // 3. 递归展开子部门
            List<Long> deptIds = expandChildDepts(userDeptId, tenantId);
            deptIds.add(userDeptId);
            dto.setDeptIds(deptIds);
        }
        return dto;
    }
    
    private List<Long> expandChildDepts(Long parentId, Long tenantId) {
        // 递归查询 system_dept 表获取所有子部门
        return deptMapper.selectChildDeptIds(parentId, tenantId);
    }
}
```

#### 步骤 1.4：新增 API Controller
```java
// bio-ai-java/src/main/java/com/bio/ai/controller/DataPermissionController.java
@RestController
@RequestMapping("/bio-ai/data-permission")
public class DataPermissionController {
    @Autowired
    private DataPermissionService dataPermissionService;
    
    @GetMapping("/dept-ids")
    public CommonResult<DeptPermissionDTO> getDeptIds(
            @RequestParam Long userId,
            @RequestParam Long tenantId) {
        return CommonResult.success(
            dataPermissionService.getDeptPermission(userId, tenantId)
        );
    }
}
```

#### 步骤 1.5：单元测试
```java
// 测试用例覆盖：
// 1. 普通用户返回本部门 + 子部门 ID
// 2. 管理员返回 isAdmin=true, deptIds=[]
// 3. 跨租户请求返回空或拒绝
```

---

### 14.2 Milestone 2：SQL 权限注入（Python 端）

#### 步骤 2.1：安装依赖
```bash
pip install sqlglot==26.0.0
# 更新 requirements.txt
echo "sqlglot==26.0.0" >> requirements.txt
```

#### 步骤 2.2：创建权限服务客户端
```python
# app/services/permission_service.py
from typing import Optional
from pydantic import BaseModel
from app.core.http_client import HttpClient
from app.core.config import settings

class DeptPermission(BaseModel):
    dept_ids: list[int]
    is_admin: bool
    tenant_id: int

class PermissionService:
    def __init__(self):
        self.http_client = HttpClient(base_url=settings.JAVA_SERVICE_URL)
    
    async def get_dept_permission(
        self, 
        user_id: int, 
        tenant_id: int
    ) -> DeptPermission:
        """调用 Java 端获取用户部门权限范围"""
        response = await self.http_client.get(
            "/bio-ai/data-permission/dept-ids",
            params={"userId": user_id, "tenantId": tenant_id}
        )
        return DeptPermission(**response["data"])

# 单例
permission_service = PermissionService()
```

#### 步骤 2.3：创建 SQL 重写器
```python
# app/text2sql/sql_rewriter.py
import sqlglot
from sqlglot import exp
from typing import Optional

class SQLRewriter:
    """基于 AST 的 SQL 权限注入器"""
    
    # 豁免表清单（无 dept_id 字段的表）
    EXEMPT_TABLES = {"system_config", "system_dict", "metadata_table"}
    
    def __init__(self, dialect: str = "mysql"):
        self.dialect = dialect
    
    def inject_dept_filter(
        self, 
        sql: str, 
        dept_ids: list[int],
        tenant_id: Optional[int] = None
    ) -> str:
        """
        对所有非豁免表注入 dept_id IN (dept_ids) 条件
        
        Args:
            sql: 原始 SQL
            dept_ids: 允许访问的部门 ID 列表
            tenant_id: 租户 ID（可选，用于注入 tenant_id 过滤）
        
        Returns:
            注入权限条件后的 SQL
        """
        if not dept_ids:
            return sql
        
        ast = sqlglot.parse_one(sql, dialect=self.dialect)
        
        # 收集所有表
        tables = self._extract_tables(ast)
        
        # 构建条件
        conditions = []
        for table_name, alias in tables:
            if table_name.lower() in self.EXEMPT_TABLES:
                continue
            
            table_ref = alias or table_name
            # dept_id IN (1, 2, 3)
            dept_condition = exp.In(
                this=exp.Column(
                    this=exp.Identifier(this="dept_id"),
                    table=exp.Identifier(this=table_ref)
                ),
                expressions=[exp.Literal.number(d) for d in dept_ids]
            )
            conditions.append(dept_condition)
            
            # 可选：tenant_id = X
            if tenant_id:
                tenant_condition = exp.EQ(
                    this=exp.Column(
                        this=exp.Identifier(this="tenant_id"),
                        table=exp.Identifier(this=table_ref)
                    ),
                    expression=exp.Literal.number(tenant_id)
                )
                conditions.append(tenant_condition)
        
        if not conditions:
            return sql
        
        # 合并条件
        combined_condition = conditions[0]
        for cond in conditions[1:]:
            combined_condition = exp.And(
                this=combined_condition,
                expression=cond
            )
        
        # 注入到 WHERE
        ast = self._inject_where(ast, combined_condition)
        
        return ast.sql(dialect=self.dialect)
    
    def _extract_tables(self, ast) -> list[tuple[str, Optional[str]]]:
        """提取 SQL 中的所有表名和别名"""
        tables = []
        for table in ast.find_all(exp.Table):
            table_name = table.name
            alias = table.alias if table.alias else None
            tables.append((table_name, alias))
        return tables
    
    def _inject_where(self, ast, condition: exp.Expression):
        """将条件注入到 WHERE 子句"""
        select = ast.find(exp.Select)
        if select:
            where = select.find(exp.Where)
            if where:
                # 已有 WHERE，用 AND 连接
                where.this = exp.And(
                    this=where.this,
                    expression=condition
                )
            else:
                # 无 WHERE，新增
                select.set("where", exp.Where(this=condition))
        return ast
    
    def enforce_limit(self, sql: str, max_limit: int = 10000) -> str:
        """强制添加或收紧 LIMIT"""
        ast = sqlglot.parse_one(sql, dialect=self.dialect)
        select = ast.find(exp.Select)
        
        if select:
            limit = select.find(exp.Limit)
            if limit:
                # 已有 LIMIT，取较小值
                current_limit = int(limit.expression.this)
                if current_limit > max_limit:
                    limit.expression.this = str(max_limit)
            else:
                # 无 LIMIT，添加
                select.set("limit", exp.Limit(
                    expression=exp.Literal.number(max_limit)
                ))
        
        return ast.sql(dialect=self.dialect)

# 单例
sql_rewriter = SQLRewriter()
```

#### 步骤 2.4：集成到执行链路
```python
# app/services/data_chat_service.py
from app.services.permission_service import permission_service
from app.text2sql.sql_rewriter import sql_rewriter
from app.text2sql.sql_validator import SQLValidator
from app.datasource.connection_manager import datasource_manager

class DataChatService:
    def __init__(self):
        self.sql_validator = SQLValidator()
    
    async def execute_query(
        self,
        sql: str,
        datasource_id: int,
        user_id: int,
        tenant_id: int
    ) -> dict:
        """执行查询（带权限注入）"""
        
        # 1. 获取用户权限范围
        permission = await permission_service.get_dept_permission(
            user_id, tenant_id
        )
        
        # 2. SQL 安全校验（先校验原始 SQL）
        validation = self.sql_validator.validate(sql)
        if not validation.is_safe:
            raise ValueError(f"SQL 安全校验失败: {validation.reason}")
        
        # 3. 权限注入（非管理员）
        if not permission.is_admin:
            sql = sql_rewriter.inject_dept_filter(
                sql, 
                permission.dept_ids,
                tenant_id=permission.tenant_id
            )
        else:
            # 管理员也注入 tenant_id（确保不跨租户）
            sql = sql_rewriter.inject_dept_filter(
                sql,
                dept_ids=[],  # 不限部门
                tenant_id=permission.tenant_id
            )
        
        # 4. 强制 LIMIT
        sql = sql_rewriter.enforce_limit(sql, max_limit=10000)
        
        # 5. 二次校验（注入后的 SQL）
        validation = self.sql_validator.validate(sql)
        if not validation.is_safe:
            raise ValueError(f"注入后 SQL 校验失败: {validation.reason}")
        
        # 6. 执行
        result = await datasource_manager.execute(datasource_id, sql)
        
        return {
            "sql": sql,
            "columns": result.columns,
            "rows": result.rows,
            "row_count": len(result.rows)
        }

# 单例
data_chat_service = DataChatService()
```

#### 步骤 2.5：单元测试
```python
# tests/test_sql_rewriter.py
import pytest
from app.text2sql.sql_rewriter import SQLRewriter

class TestSQLRewriter:
    def setup_method(self):
        self.rewriter = SQLRewriter()
    
    def test_inject_dept_filter_simple(self):
        sql = "SELECT * FROM plant"
        result = self.rewriter.inject_dept_filter(sql, [10, 11])
        assert "dept_id IN (10, 11)" in result
    
    def test_inject_dept_filter_with_alias(self):
        sql = "SELECT * FROM plant p WHERE p.status = 1"
        result = self.rewriter.inject_dept_filter(sql, [10])
        assert "p.dept_id IN (10)" in result
    
    def test_inject_dept_filter_join(self):
        sql = """
        SELECT p.name, s.name 
        FROM plant p 
        JOIN species s ON p.species_id = s.id
        """
        result = self.rewriter.inject_dept_filter(sql, [10, 11])
        assert "p.dept_id IN" in result
        assert "s.dept_id IN" in result
    
    def test_exempt_table(self):
        sql = "SELECT * FROM system_config"
        result = self.rewriter.inject_dept_filter(sql, [10])
        assert "dept_id" not in result
    
    def test_enforce_limit(self):
        sql = "SELECT * FROM plant"
        result = self.rewriter.enforce_limit(sql, 1000)
        assert "LIMIT 1000" in result
    
    def test_enforce_limit_reduce(self):
        sql = "SELECT * FROM plant LIMIT 50000"
        result = self.rewriter.enforce_limit(sql, 10000)
        assert "LIMIT 10000" in result
```

---

### 14.3 Milestone 3：BI 输出

#### 步骤 3.1：定义响应模型

---

## 15. 数据分析模块升级（Data Analysis Enhancement）

> 基于用户界面需求（快速分析、数据指标、趋势分析）和 DB-GPT 的 ChatDashboard 模式。

### 15.1 功能规划

| 菜单项 | 功能描述 | 当前状态 | DB-GPT 参考 |
|-------|---------|---------|-------------|
| **快速分析** | 自然语言问答 → 即时图表/洞察 | 已有基础（`/analysis/quick`） | `ChatDashboardScene` |
| **数据指标** | 计算/展示关键指标（香农指数等） | 已有基础（`/analysis/metrics`） | `VisDashboard` |
| **趋势分析** | 时序数据趋势、同比环比 | 待开发 | `ReportAnalystOperator` |

### 15.2 快速分析升级（Quick Analysis Enhancement）

#### 15.2.1 当前能力
- 接受自然语言问题，返回文本答案
- 基于 LLM 直接回答

#### 15.2.2 升级目标
- **输入**：自然语言问题 + 可选数据源
- **输出**：
  - `semantic`：意图解析（维度/指标/时间范围）
  - `data`：SQL 执行结果（columns + rows）
  - `viz`：图表规范（GPT-Vis 协议）
  - `insights`：洞察要点（3-5 条）
  - `followups`：追问建议

#### 15.2.3 实现方案
```python
# app/api/v1/analysis.py - 升级 quick_analysis 接口

class QuickAnalysisResponse(BaseModel):
    question: str
    semantic: Optional[SemanticParse] = None
    sql_plan: Optional[SQLPlan] = None
    data: Optional[DataResult] = None
    viz: Optional[VizSpec] = None
    insights: List[str] = []
    followups: List[str] = []
    meta: AnalysisMeta

class SemanticParse(BaseModel):
    intent: str  # trend | comparison | distribution | ranking | detail
    dimensions: List[str]
    metrics: List[str]
    filters: List[Dict[str, Any]]
    time_range: Optional[TimeRange] = None

class VizSpec(BaseModel):
    """GPT-Vis 协议规范"""
    chart_type: str  # line | bar | pie | scatter | table | kpi | area
    title: str
    x_field: Optional[str] = None
    y_field: Optional[str] = None
    series_field: Optional[str] = None
    aggregation: Optional[str] = None  # sum | avg | count | max | min
    unit: Optional[str] = None
    sort_order: Optional[str] = None  # desc | asc | none
```

### 15.3 数据指标升级（Metrics Enhancement）

#### 15.3.1 当前能力
- 计算生物多样性指标（香农指数、辛普森指数）
- 基于物种数据

#### 15.3.2 升级目标
- **指标库**：支持自定义指标定义（名称/计算公式/单位）
- **多数据源**：支持从不同数据源计算指标
- **实时计算**：支持按时间/部门/区域筛选后计算
- **可视化**：KPI 卡片 + 趋势迷你图

#### 15.3.3 实现方案
```python
# app/models/metrics.py

class MetricDefinition(BaseModel):
    id: str
    name: str
    description: str
    formula: str  # SQL 表达式或 Python 函数
    unit: str
    category: str  # biodiversity | conservation | inventory
    datasource_id: Optional[int] = None

class MetricValue(BaseModel):
    metric_id: str
    value: float
    unit: str
    timestamp: datetime
    trend: Optional[float] = None  # 同比/环比变化率
    sparkline: Optional[List[float]] = None  # 迷你趋势图数据
```

### 15.4 趋势分析（Trend Analysis - 新增）

#### 15.4.1 功能设计
- **时间维度**：支持按年/季/月/周/日粒度
- **对比维度**：同比、环比、自定义对比期
- **异常检测**：自动识别异常波动点
- **归因分析**：分析波动原因（参考 DB-GPT ReportGenerationAgent）

#### 15.4.2 接口设计
```python
# POST /ai-api/v1/analysis/trend

class TrendAnalysisRequest(BaseModel):
    metric: str  # 指标名称或 SQL 表达式
    time_field: str  # 时间字段
    time_range: TimeRange
    granularity: str  # year | quarter | month | week | day
    compare_type: Optional[str] = None  # yoy | mom | custom
    group_by: Optional[List[str]] = None  # 分组维度
    filters: Optional[Dict[str, Any]] = None
    datasource_id: int

class TrendAnalysisResponse(BaseModel):
    data: List[TrendDataPoint]
    viz: VizSpec
    insights: List[str]
    anomalies: List[AnomalyPoint]
    attribution: Optional[str] = None  # 归因分析结果

class TrendDataPoint(BaseModel):
    time: str
    value: float
    compare_value: Optional[float] = None
    change_rate: Optional[float] = None
```

---

## 16. 分析报告模块升级（Report Generation Enhancement）

> 基于用户界面需求（报告列表、生成报告、报告模板）和 DB-GPT 的 ReportGenerationAgent 模式。

### 16.1 功能规划

| 菜单项 | 功能描述 | 当前状态 | DB-GPT 参考 |
|-------|---------|---------|-------------|
| **报告列表** | 查看/管理已生成的报告 | 已有基础（`/reports`） | - |
| **生成报告** | 创建新的分析报告 | 已有基础（`/reports/generate`） | `ReportGenerationAgent` |
| **报告模板** | 管理报告模板 | 待开发 | `chat_dashboard/template/` |

### 16.2 报告模板系统（Report Templates）

#### 16.2.1 功能设计
- **预设模板**：物种分布、保护状况、生态趋势等
- **自定义模板**：用户可创建/编辑模板
- **模板结构**：章节定义、数据源配置、图表配置

#### 16.2.2 模板数据结构
```python
# app/models/report_template.py

class ReportTemplate(BaseModel):
    id: str
    name: str
    description: str
    category: str  # biodiversity | conservation | inventory | custom
    tenant_id: int
    created_by: int
    is_system: bool = False  # 系统预设模板
    sections: List[ReportSection]
    variables: List[TemplateVariable]
    created_at: datetime
    updated_at: datetime

class ReportSection(BaseModel):
    id: str
    title: str
    order: int
    type: str  # text | chart | table | kpi | ai_insight
    content_template: Optional[str] = None  # Markdown 模板
    chart_config: Optional[VizSpec] = None
    data_query: Optional[str] = None  # SQL 或数据源配置
    ai_prompt: Optional[str] = None  # AI 生成提示词

class TemplateVariable(BaseModel):
    name: str
    label: str
    type: str  # date | text | number | select
    required: bool = False
    default_value: Optional[Any] = None
    options: Optional[List[str]] = None
```

#### 16.2.3 接口设计
```python
# app/api/v1/report_templates.py

# GET /ai-api/v1/report-templates - 列出模板
# POST /ai-api/v1/report-templates - 创建模板
# GET /ai-api/v1/report-templates/{id} - 获取模板详情
# PUT /ai-api/v1/report-templates/{id} - 更新模板
# DELETE /ai-api/v1/report-templates/{id} - 删除模板
# POST /ai-api/v1/report-templates/{id}/generate - 基于模板生成报告
```

### 16.3 报告生成升级（Report Generation Enhancement）

#### 16.3.1 当前能力
- 创建报告 → 执行分析 → 生成 Markdown/HTML
- 支持预设分析类型

#### 16.3.2 升级目标（参考 DB-GPT ReportGenerationAgent）
- **多段落结构**：摘要 → 数据概览 → 图表分析 → 洞察结论 → 建议
- **AI 增强**：
  - 自动生成执行摘要
  - 自动识别关键发现
  - 自动生成建议
- **可视化丰富**：支持多图表嵌入
- **导出格式**：HTML / PDF / Word / Markdown

#### 16.3.3 报告生成流程（AWEL 风格）
```
START
  ↓
TOOL(fetch_data)  ← 获取数据（多个数据源）
  ↓
TOOL(calculate_metrics)  ← 计算指标
  ↓
LLM(generate_insights)  ← 生成洞察（参考 ReportAnalystOperator）
  ↓
TOOL(render_charts)  ← 渲染图表（GPT-Vis）
  ↓
LLM(compose_report)  ← 组装报告（参考 ReportGenerationAction）
  ↓
TOOL(export_format)  ← 导出格式
  ↓
END
```

### 16.4 报告数据结构（参考 DB-GPT）

```python
# app/models/report.py - 升级版

class ReportData(BaseModel):
    """参考 DB-GPT ReportData"""
    id: str
    template_id: Optional[str] = None
    template_name: str
    title: str
    summary: str  # 执行摘要
    sections: List[ReportSectionData]
    charts: List[ChartData]
    insights: List[str]
    recommendations: List[str]
    meta: ReportMeta

class ChartData(BaseModel):
    """参考 DB-GPT ChartData"""
    chart_uid: str
    chart_name: str
    chart_type: str  # line | bar | pie | scatter | table | kpi
    chart_desc: str
    chart_sql: Optional[str] = None
    column_name: List[str]
    values: List[Dict[str, Any]]
    style: Optional[Dict[str, Any]] = None

class ReportSectionData(BaseModel):
    section_id: str
    title: str
    content: str  # Markdown 内容
    charts: List[str] = []  # ChartData uid 引用
    order: int
```

---

## 17. 工作流管理模块升级（Workflow Management Enhancement）

> 基于用户界面需求（工作流列表、执行记录）和 DB-GPT 的 AWEL 模式。

### 17.1 功能规划

| 菜单项 | 功能描述 | 当前状态 | DB-GPT 参考 |
|-------|---------|---------|-------------|
| **工作流列表** | 查看/管理工作流定义 | 已有基础（`/workflows`） | `flow/service` |
| **执行记录** | 查看工作流执行历史 | 已有基础（`/workflows/{id}/executions`） | `FlowCategory` |

### 17.2 当前工作流能力

bio-ai-service 已具备工作流引擎（`app/workflow/engine.py`）：
- **DAG 执行**：支持有向无环图结构
- **节点类型**：START、END、LLM、TOOL、CONDITION、PARALLEL、HUMAN
- **并行执行**：支持并行分支
- **人工确认**：支持人工审批节点
- **状态持久化**：执行状态可追踪

### 17.3 升级目标（对齐 DB-GPT AWEL）

#### 17.3.1 工作流分类（FlowCategory）
```python
# 参考 DB-GPT FlowCategory
class WorkflowCategory(str, Enum):
    CHAT_FLOW = "chat_flow"       # 对话式流程
    DATA_ANALYSIS = "data_analysis"  # 数据分析流程
    REPORT_GEN = "report_gen"     # 报告生成流程
    AGENT_FLOW = "agent_flow"     # Agent 流程
    COMMON = "common"             # 通用流程
```

#### 17.3.2 新增 Operator 类型（对齐 DB-GPT）

| Operator | 描述 | DB-GPT 参考 |
|----------|------|-------------|
| `SchemaLinkingOperator` | Schema 筛选 | `HODatasourceRetrieverOperator` |
| `Text2SQLOperator` | 自然语言转 SQL | `SqlGenOperator` |
| `SQLExecuteOperator` | 执行 SQL | `HODatasourceExecutorOperator` |
| `ChartOperator` | 生成图表规范 | `ChartDrawOperator` |
| `ReportOperator` | 生成报告 | `ReportAnalystOperator` |
| `InsightOperator` | 生成洞察 | `StringJoinOperator` |

#### 17.3.3 预设工作流模板

```python
# app/workflow/templates/data_analysis_bi.py

DATA_ANALYSIS_BI_WORKFLOW = WorkflowDefinition(
    id="tpl_data_analysis_bi",
    name="数据分析 BI 工作流",
    description="自然语言 → SQL → 执行 → 图表 → 洞察",
    category=WorkflowCategory.DATA_ANALYSIS,
    is_template=True,
    nodes=[
        WorkflowNode(id="start", type=NodeType.START, name="开始"),
        WorkflowNode(
            id="schema_link",
            type=NodeType.TOOL,
            name="Schema Linking",
            config={"tool": "schema_linker", "top_k": 10}
        ),
        WorkflowNode(
            id="text2sql",
            type=NodeType.LLM,
            name="Text2SQL",
            config={"prompt_template": "text2sql_v1", "model": "deepseek"}
        ),
        WorkflowNode(
            id="permission_inject",
            type=NodeType.TOOL,
            name="权限注入",
            config={"tool": "sql_rewriter"}
        ),
        WorkflowNode(
            id="sql_execute",
            type=NodeType.TOOL,
            name="SQL 执行",
            config={"tool": "sql_executor", "max_rows": 10000}
        ),
        WorkflowNode(
            id="bi_output",
            type=NodeType.LLM,
            name="BI 输出生成",
            config={"prompt_template": "bi_output_v1", "model": "deepseek"}
        ),
        WorkflowNode(id="end", type=NodeType.END, name="结束"),
    ],
    edges=[
        WorkflowEdge(source="start", target="schema_link"),
        WorkflowEdge(source="schema_link", target="text2sql"),
        WorkflowEdge(source="text2sql", target="permission_inject"),
        WorkflowEdge(source="permission_inject", target="sql_execute"),
        WorkflowEdge(source="sql_execute", target="bi_output"),
        WorkflowEdge(source="bi_output", target="end"),
    ]
)
```

### 17.4 执行记录增强

#### 17.4.1 当前能力
- 记录执行 ID、状态、开始/结束时间、耗时
- 记录每个节点的执行状态和输出

#### 17.4.2 升级目标
- **可视化追踪**：DAG 图形化展示执行路径
- **性能指标**：
  - 各节点耗时统计
  - LLM Token 消耗统计
  - SQL 执行耗时
- **错误诊断**：详细错误堆栈、失败节点定位
- **重试机制**：支持从失败节点重试

#### 17.4.3 执行记录数据结构
```python
# app/workflow/models.py - 升级版

class WorkflowExecution(BaseModel):
    id: str
    workflow_id: str
    workflow_name: str
    category: WorkflowCategory
    tenant_id: int
    user_id: int
    status: ExecutionStatus
    input_data: Dict[str, Any]
    output_data: Optional[Dict[str, Any]] = None
    context: Dict[str, Any] = {}
    node_executions: List[NodeExecution] = []
    current_node_id: Optional[str] = None
    started_at: datetime
    completed_at: Optional[datetime] = None
    duration_ms: Optional[float] = None
    error: Optional[str] = None
    # 新增统计字段
    llm_tokens_used: int = 0
    sql_queries_count: int = 0
    retry_count: int = 0

class NodeExecution(BaseModel):
    node_id: str
    node_name: str
    node_type: NodeType
    status: ExecutionStatus
    input_data: Dict[str, Any] = {}
    output_data: Optional[Dict[str, Any]] = None
    started_at: datetime
    completed_at: Optional[datetime] = None
    duration_ms: Optional[float] = None
    error: Optional[str] = None
    # 新增统计字段
    llm_tokens: Optional[int] = None
    sql_query: Optional[str] = None
    sql_duration_ms: Optional[float] = None
```

---

## 18. 前端集成方案

> 基于用户提供的菜单截图，对应后端 API 的前端集成建议。

### 18.1 数据分析（数据分析）菜单

| 子菜单 | 后端 API | 前端组件建议 |
|-------|---------|-------------|
| 快速分析 | `POST /ai-api/v1/analysis/quick` | 输入框 + 结果面板（表格/图表/洞察） |
| 数据指标 | `GET /ai-api/v1/analysis/metrics` | KPI 卡片网格 + 筛选器 |
| 趋势分析 | `POST /ai-api/v1/analysis/trend` | 时间选择器 + 折线图 + 对比面板 |

### 18.2 分析报告（分析报告）菜单

| 子菜单 | 后端 API | 前端组件建议 |
|-------|---------|-------------|
| 报告列表 | `GET /ai-api/v1/reports` | 表格 + 状态标签 + 操作按钮 |
| 生成报告 | `POST /ai-api/v1/reports/generate` | 模板选择 + 参数表单 + 进度条 |
| 报告模板 | `GET /ai-api/v1/report-templates` | 模板卡片 + 编辑器 |

### 18.3 工作流管理（工作流管理）菜单

| 子菜单 | 后端 API | 前端组件建议 |
|-------|---------|-------------|
| 工作流列表 | `GET /ai-api/v1/workflows` | 表格 + 分类筛选 + 启用/禁用 |
| 执行记录 | `GET /ai-api/v1/workflows/{id}/executions` | 表格 + 状态筛选 + 详情弹窗 |

### 18.4 图表渲染建议

- **图表库**：推荐 ECharts（与 DB-GPT GPT-Vis 兼容）
- **图表类型映射**：

| VizSpec.chart_type | ECharts 类型 | 备注 |
|-------------------|--------------|------|
| `line` | line | 趋势图 |
| `bar` | bar | 柱状图 |
| `pie` | pie | 饼图 |
| `scatter` | scatter | 散点图 |
| `table` | - | 使用前端表格组件 |
| `kpi` | - | KPI 卡片组件 |
| `area` | line (areaStyle) | 面积图 |

---

## 19. 详细开发任务清单

### Phase 1：数据分析增强（2 周）

| 任务 | 优先级 | 预估工时 | 依赖 |
|-----|-------|---------|-----|
| 升级 `QuickAnalysisResponse` 模型 | P0 | 4h | - |
| 实现 `SemanticParse` 意图解析 | P0 | 8h | LLM |
| 实现 `VizSpec` 图表规范生成 | P0 | 8h | LLM |
| 新增趋势分析接口 | P1 | 16h | - |
| 新增异常检测逻辑 | P2 | 8h | 趋势分析 |
| 前端快速分析组件 | P1 | 16h | 后端 API |
| 前端趋势分析组件 | P1 | 12h | 后端 API |

### Phase 2：报告模板系统（2 周）

| 任务 | 优先级 | 预估工时 | 依赖 |
|-----|-------|---------|-----|
| 设计报告模板数据模型 | P0 | 4h | - |
| 实现模板 CRUD 接口 | P0 | 8h | 数据模型 |
| 预设系统模板（物种分布/保护状况） | P1 | 8h | CRUD |
| 模板变量渲染引擎 | P1 | 12h | - |
| 报告生成工作流 | P1 | 16h | 工作流引擎 |
| 前端模板管理页面 | P1 | 16h | 后端 API |
| 前端报告生成页面 | P1 | 12h | 后端 API |

### Phase 3：工作流增强（2 周）

| 任务 | 优先级 | 预估工时 | 依赖 |
|-----|-------|---------|-----|
| 新增工作流分类（FlowCategory） | P0 | 4h | - |
| 实现 Schema Linking Operator | P0 | 12h | 权限模块 |
| 实现 Chart Operator | P1 | 8h | VizSpec |
| 实现 Report Operator | P1 | 8h | 报告模块 |
| 预设数据分析 BI 工作流模板 | P1 | 8h | Operators |
| 执行记录增强（统计字段） | P2 | 8h | - |
| 前端工作流可视化 | P2 | 20h | 后端 API |

### Phase 4：集成与测试（1 周）

| 任务 | 优先级 | 预估工时 | 依赖 |
|-----|-------|---------|-----|
| 端到端集成测试 | P0 | 12h | 全部 |
| 性能测试 | P1 | 8h | 全部 |
| 文档更新 | P1 | 4h | 全部 |
| README 更新 | P1 | 2h | 全部 |

---

*文档版本：v4.0 | 更新日期：2025-01-XX | 借鉴来源：DB-GPT 本地仓库*

---

## 附录 A：DB-GPT 源码核心模式参考

> 以下代码模式摘自 DB-GPT 本地仓库，供 bio-ai-service 实现参考。

### A.1 Schema Linking 模式

**DB-GPT 路径**: `dbgpt_ext/rag/schemalinker/schema_linking.py`

**核心思路**: 通过 LLM 从全量 schema 中筛选出与问题相关的表/字段。

**关键代码**:
- `SchemaLinking` 类支持三种模式：全量 schema、向量相似度 Top-K、LLM 精筛
- Prompt 模板通过 few-shot 示例引导 LLM 输出相关表列表
- `_schema_linking_with_vector_db()` 使用向量存储做语义检索

**bio-ai-service 适配**: 新建 `app/text2sql/schema_linker.py`，复用现有 `DatasourceManager` 的 schema 缓存。

---

### A.2 AWEL DAG 工作流模式

**DB-GPT 路径**: `examples/awel/simple_nl_schema_sql_chart_example.py`

**核心思路**: 使用 DAG + Operator 编排 Text2SQL 流程。

**关键 Operator**:
- `SchemaLinkingOperator`: 调用 SchemaLinking 筛选 schema
- `SqlGenOperator`: 调用 LLM 生成 SQL
- `SqlExecOperator`: 执行 SQL 返回 DataFrame
- `ChartDrawOperator`: 生成图表
- `JoinOperator`: 合并多个输入（query + schema → prompt）

**DAG 编排**: `trigger >> request_handle >> query_op >> schema_linking_op >> prompt_join_op >> sql_gen_op >> sql_exec_op >> chart_op`

**bio-ai-service 适配**: 复用现有 `app/workflow/engine.py`，新建 `app/workflow/templates/data_chat_bi.py` 模板。

---

### A.3 SMMF 模型控制器模式

**DB-GPT 路径**: `dbgpt/model/cluster/controller/controller.py`

**核心思路**: 通过 ModelController + Registry 管理多模型实例。

**关键组件**:
- `BaseModelController`: 抽象基类，定义 register/deregister/get_all_instances/send_heartbeat
- `LocalModelController`: 本地模型控制器，使用 ModelRegistry 存储模型元数据
- `ModelRegistryClient`: 远程模型控制器客户端

**bio-ai-service 适配**: 新建 `app/core/model_router.py`，实现任务类型 → 模型路由 + 降级策略。

---

### A.4 Chat Dashboard 图表输出模式

**DB-GPT 路径**: `dbgpt_app/scene/chat_dashboard/out_parser.py`

**核心数据结构**:
- `ChartItem(sql, title, thoughts, showcase)`: 单个图表项
- `ChartData`: 包含 chart_uid, chart_name, chart_type, chart_sql, column_name, values
- `ReportData`: 包含 conv_uid, template_name, charts 列表

**chart_type 枚举**: response_line_chart, response_bar_chart, response_pie_chart, response_table, response_scatter_chart

**bio-ai-service 适配**: 定义 `app/models/bi_output.py` 的 `VizSpec` 和 `BIOutput` 模型。

---

### A.5 Chat DB Auto Execute 模式

**DB-GPT 路径**: `dbgpt_app/scene/chat_db/auto_execute/chat.py`

**核心流程**:
1. `generate_input_values()`: 获取 schema 摘要（带 Top-K 筛选）
2. 调用 `DBSummaryClient.get_db_summary()` 做 Schema Linking
3. 降级策略：Schema Linking 失败 → 全量 schema（截断到 `schema_max_tokens`）
4. `do_action()`: 执行 SQL 返回 DataFrame

**配置项**:
- `schema_retrieve_top_k`: Schema Linking 返回的表数量
- `schema_max_tokens`: 全量 schema 最大 token 数
- `max_num_results`: SQL 返回最大行数

**bio-ai-service 适配**: 在 `app/services/data_chat_service.py` 中实现类似流程。

---

### A.6 GPT-Vis 可视化协议

**DB-GPT 路径**: `dbgpt/vis/__init__.py`

**核心组件**:
- `VisChart`: 图表可视化
- `VisDashboard`: 仪表盘可视化
- `VisCode`: 代码可视化
- `VisAgentPlans`: Agent 计划可视化

**bio-ai-service 适配**: 定义 `VizSpec` 模型，前端使用 ECharts 渲染。
