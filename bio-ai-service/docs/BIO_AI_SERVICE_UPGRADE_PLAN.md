# Bio AI Service 升级计划（参考 Open Notebook）

本文档为 `bio-ai-service` 的详细升级计划，目标是借鉴 **Open Notebook** 的成熟工程实践（API-first、可扩展、异步任务、运行时配置、可观测性、清晰的模块边界），并结合 BiodiveristySystem 的既有约束（**多租户默认开启**、与 Java 后端 OAuth2/权限体系集成、Qdrant 向量库、Text-to-SQL、工作流编排），给出可落地的 **分阶段实施方案**。

---

## 1. 背景与对标结论（Open Notebook 可复用的关键模式）

从 Open Notebook 的代码与工程结构中，最值得复用到 bio-ai-service 的模式如下：

- **API-First 架构**
  - 前端/外部集成都只通过 API 访问能力；UI 不承载业务逻辑。
- **运行时配置探测 + 版本/健康自检**
  - 前端在运行时探测 API 位置与可用性，降低反向代理/多环境部署复杂度。
  - 后端暴露 `/config`、`/health`、`/docs`，并能输出版本、依赖组件状态。
- **异步优先（Async-first）+ 后台任务系统**
  - 对“文档解析/向量化/长推理/报告生成/长链路工作流”等操作采用后台任务与状态查询，减少请求阻塞，提升可靠性。
- **数据库迁移在启动阶段自动执行并 Fail-fast**
  - 启动即校验 schema 版本，避免“运行时才发现数据结构不匹配”。
- **多模型/多 Provider 统一抽象层**
  - 以统一“模型能力接口”封装 DeepSeek/Qwen/未来本地模型（Ollama/LM Studio）差异，实现可扩展与可降级。
- **清晰的领域层（domain）与基础设施层（infra）隔离**
  - 业务对象、用例与路由层解耦，便于测试与演进。

这些模式与 bio-ai-service 已有实践（OAuth2 Redis 验证、多租户、限流、可观测性、SSE、Text-to-SQL、Workflow DAG）并不冲突，属于“工程化增强与可扩展升级”。

---

## 2. bio-ai-service 现状概览（基于仓库检查）

### 2.1 已具备能力

- **FastAPI** 服务入口：`app/main.py`
- **多租户中间件**：`TenantMiddleware`（默认 tenant=1，Token 优先）
- **OAuth2 Token 复用 Java 后端**：Redis key `oauth2_access_token:{token}`
- **统一响应结构**：`CommonResult`
- **限流 + 请求日志 + TraceId**：`RateLimitMiddleware`、`RequestLoggingMiddleware`
- **Prometheus 指标**：`/ai-api/v1/metrics`
- **模块**：知识库、RAG 对话、数据分析、报告、Text-to-SQL、工作流编排
- **向量库**：Qdrant
- **元数据存储**：MySQL（`bio_ai_db_url`，并与 ruoyi-vue-pro 连接）

### 2.2 关键短板（对标 Open Notebook）

- **后台任务体系不统一**：长任务（解析/向量化/工作流/报告/数据分析）需要统一的 Job/Command 抽象与状态查询。
- **配置/版本能力不统一**：缺少类似 Open Notebook 的“运行时配置探测 + 服务端 config 输出 + 组件状态”闭环（尽管已有 health/metrics）。
- **领域层与路由层边界可进一步收敛**：便于单测与长期演进。
- **依赖版本较老**：`langchain==0.1.0`、`llama-index==0.9.x`、`openai==1.7.0`，后续升级成本会越来越高（兼容性风险逐步增加）。
- **可扩展性与插件化**：Text-to-SQL、Workflow 的“节点工具/能力”已存在雏形，可进一步标准化为“工具注册表 + 权限/审计/限流”统一框架。

---

## 3. 升级目标（Roadmap KPI）

- **G1：稳定性**
  - 长任务全面异步化，提供状态查询、可重试、可取消。
  - 文档处理/向量化失败具备可观测性与可恢复路径。
- **G2：可扩展性**
  - 模型/工具/工作流节点可插件式扩展。
  - API 版本化与契约测试，降低前后端联动风险。
- **G3：多租户与权限一致性（默认开启）**
  - 任何存储（Qdrant / MySQL / Redis 缓存 / 文件）均必须 tenant 隔离。
  - Data permission / dept permission 注入策略可配置、可审计、可回滚。
- **G4：部署与运维体验**
  - 明确 dev/prod 部署差异，提供一键启动（Docker Compose）与健康自检。
  - 对接主系统时，降低反向代理与跨域配置成本。

---

## 4. 目标架构（建议落地形态）

### 4.1 分层结构建议

建议将当前 `app/` 逐步演进为更清晰的层次（允许渐进式重构）：

- **`app/api/`**：路由与 DTO（Pydantic models），只做参数校验与协议适配
- **`app/application/`**：用例层（Use Cases），编排领域对象与基础设施
- **`app/domain/`**：领域对象、领域服务、策略接口（如模型路由策略、权限注入策略）
- **`app/infra/`**：Qdrant、MySQL、Redis、文件存储、外部 HTTP（Java API）等适配
- **`app/jobs/`**：统一后台任务系统（队列、状态表、worker）

### 4.2 核心“统一抽象”建议

- **Model Gateway（模型网关）**
  - 统一 Chat / Embedding / Rerank / Tool-Calling 的接口。
  - 支持 Provider 路由、降级、熔断、成本/延迟指标。

- **Job/Command System（后台任务）**
  - 统一任务创建/查询/取消/重试。
  - 任务类型：文档解析、向量化、批量重处理、报告生成、工作流执行、异步 Text-to-SQL。

- **Runtime Config + Health/Status**
  - `/ai-api/v1/config`：输出版本、构建信息、feature flags、依赖组件连通性（Redis/MySQL/Qdrant/Java API）。
  - `/ai-api/v1/health`：基础健康 + 依赖健康（可拆分 `/health/db` `/health/qdrant`）。

---

## 5. 分阶段实施计划（Phased Implementation Plan）

> 说明：每个 Phase 都包含 **目标、交付物、验收标准、风险与回滚**。

### Phase 0：基线与风险控制（1-3 天）

- **目标**
  - 明确升级边界与兼容策略，避免影响现网。
- **交付物**
  - 本升级计划落库（本文档）
  - 建立“升级验收清单”与关键 API 契约列表
  - 为关键模块补充最小化的契约测试脚手架（pytest + httpx TestClient）
- **验收标准**
  - CI/本地能跑通核心测试集：`pytest tests/ -q`
- **风险/回滚**
  - 仅新增文档与测试，不改运行逻辑，可直接回滚。

### Phase 1：运行时配置与组件状态闭环（3-5 天）

- **目标**
  - 对标 Open Notebook：提供稳定的“前后端/运维”自检能力。
- **交付物**
  - 新增 `/ai-api/v1/config`：返回
    - `version` / `buildTime` / `gitCommit`（可选）
    - `features`（feature flags 快照）
    - `deps`: redis/mysql/qdrant/java_api 可用性（ping/简单查询）
  - 强化 `/health`：区分 liveness/readiness（如 `/health/live` `/health/ready`）
  - 配置项收敛：将关键环境变量在 README/DEPLOYMENT.md 中明确（类似 Open Notebook 的 CONFIGURATION.md）
- **验收标准**
  - Docker 环境能稳定返回 `config`，并准确反映依赖状态。
- **风险/回滚**
  - 只新增接口与轻量探测逻辑；遇到探测不稳定可通过配置关闭深度探测。

### Phase 2：统一后台任务系统（核心升级）（1-2 周）

- **目标**
  - 将“重/慢/易失败”的操作统一异步化，降低接口超时与用户等待。
- **交付物**
  - 设计 `Job` 数据模型（建议 MySQL 表 `bio_ai_job`，按 `tenant_id` 隔离）：
    - `id`, `tenant_id`, `type`, `status`, `progress`, `payload`, `result`, `error`, `created_at`, `updated_at`
  - 任务框架：
    - API：创建任务、查询任务、取消任务、重试任务
    - Worker：支持并发执行，失败重试（tenacity），幂等设计
  - 首批异步化落地范围：
    - 文档解析 → 分块 → 向量化 → 入库
    - 批量“重新处理所有文档”
    - 报告生成（含图表/洞察）
    - 工作流执行（async_mode=true 时落任务）
- **验收标准**
  - 任意长任务不阻塞请求线程；API 立即返回 `job_id`。
  - 任务状态可被前端轮询/订阅（后续可加 SSE 推送）。
- **风险/回滚**
  - 保留同步接口作为后备开关（feature flag），逐步切流。

### Phase 3：模型网关与多 Provider 统一抽象（1-2 周）

- **目标**
  - 对标 Open Notebook 的“多模型/多提供商”可配置与可演进能力。
- **交付物**
  - 统一 `ModelGateway`：
    - `chat_completion()`
    - `embeddings()`
    - （可选）`rerank()`、`tool_call()`
  - Provider 实现：DeepSeek、Qwen、Mock（保留）
  - 路由策略：优先级、失败降级、熔断、超时策略
  - 指标：不同 provider 的调用次数、错误率、延迟、token
- **验收标准**
  - 不改业务代码即可切换/新增 provider。
  - 发生 provider 故障时自动降级，并可在审计/指标中追踪。
- **风险/回滚**
  - 通过 feature flag `enable_model_routing` 控制新网关启用。

### Phase 4：知识库与检索质量升级（1-2 周）

- **目标**
  - 提升 RAG 命中率与可解释性，减少“检索不到/分块为0/回答无引用”。
- **交付物**
  - Chunking 策略升级：按文档类型差异化（PDF/Word/Excel）
  - 向量写入与检索：
    - 强制 payload 写入 `tenant_id`、`kb_id`、`doc_id`、`chunk_id`
    - 引入“引用（citations）”结构：回答中返回来源片段与位置
  - 可选能力：rerank（可先预留接口）
  - 增量更新：文档重复上传的去重/版本化策略
- **验收标准**
  - RAG 响应包含结构化引用；向量检索可回溯到原文。
  - 失败可定位：任务错误信息清晰，支持重试。
- **风险/回滚**
  - 新 chunking 可通过配置分流；旧数据保持可查。

### Phase 5：Text-to-SQL 与数据权限工程化（1-2 周）

- **目标**
  - 对标 Open Notebook “API-first + 可扩展工具体系”，让 Text-to-SQL 更安全、更可控、更易扩展。
- **交付物**
  - Schema Linking 体系增强：
    - Top-K 表选择 + LLM 精炼（已有基础，补齐评估与回退策略）
  - SQL 安全：只读校验 + AST 级权限注入（dept/data permission）
  - 审计日志：记录每次 NL→SQL 的输入、SQL、耗时、行数、是否命中权限策略（脱敏存储）
  - 结果解释：统一 BI Analyze/VizSpec 输出规范与版本管理
- **验收标准**
  - 默认严格只读；越权 SQL 被拒绝且可审计。
  - 输出结构稳定可供前端渲染。
- **风险/回滚**
  - 权限注入与 schema linking 均已有 feature flag；可按租户灰度。

### Phase 6：工作流（DAG）标准化与“工具插件化”（2-3 周）

- **目标**
  - 将 Workflow 变成“可运营”的能力：可观测、可复用模板、可控权限。
- **交付物**
  - 节点/工具注册表：
    - 每个 tool 声明：名称、输入输出 schema、权限要求、是否可异步
  - 执行记录标准化：
    - execution 表（tenant_id 隔离），记录 node trace、耗时、错误、产出
  - 支持：
    - async 执行落 Job
    - HUMAN 节点审批审计
    - 模板库版本化（可迁移）
- **验收标准**
  - 工作流执行可复盘（每个节点的输入/输出/耗时）。
  - 关键 tool 可复用且可权限控制。
- **风险/回滚**
  - 新 registry 默认兼容旧节点定义；逐步迁移。

### Phase 7：部署与运维升级（并行贯穿，约 1 周）

- **目标**
  - 降低环境差异、减少“本地可用但线上不可用”。
- **交付物**
  - 完善 docker-compose：支持 worker（如果 Phase2 引入），并提供 `profiles`（dev/prod）
  - 在 DEPLOYMENT.md 增加：
    - 与 Java 后端的依赖关系检查清单
    - 反向代理 SSE 必备配置
    - 多租户 header/token 规范
  - 增加启动自检（启动日志打印关键依赖状态）
- **验收标准**
  - 一键启动后：`/health/ready` 返回依赖状态 OK（或明确错误原因）。
- **风险/回滚**
  - 以新增 compose/profile 为主，不替换现有部署方式。

### Phase 8：UI/UX 升级（参考 Open Notebook 的交互范式）（2-4 周）

> 目标：在不改变现有 ruoyi-vue-pro 前端体系前提下，借鉴 Open Notebook 的信息架构与交互体验，让 BioAI 前端从“功能堆叠”升级为“研究/分析工作台”。

- **目标**
  - 建立统一的「对话 + 上下文 + 来源/输出」工作台体验。
  - UI 能清晰表达：多知识库上下文、引用来源、后台任务进度、模型选择/降级、错误与连接状态。

- **交付物（对标 Open Notebook 的关键体验点）**
  - **三栏/多栏工作台布局（核心）**
    - 左栏：会话/任务/知识库入口（Conversation 列表、最近任务、知识库快捷切换）。
    - 中栏：主工作区（Chat / Data Chat / Workflow 执行），统一为“流式对话 + 过程可视化”。
    - 右栏：上下文/来源与输出（Sources/Citations、Notes/Insight、SQL/图表/VizSpec、执行日志）。
  - **连接守卫（Connection Guard）与错误边界（Error Boundary）**
    - 启动时自动探测 `/ai-api/v1/health/ready` 与 `/ai-api/v1/config`，在页面顶部展示“依赖状态：Redis/MySQL/Qdrant/Java API/LLM”。
    - 统一错误展示（例如 token 失效、租户缺失、依赖不可用、任务失败），并给出可操作建议。
  - **上下文控制（Context Control）**
    - 对话时可选择：
      - 知识库（支持多选/优先级）
      - 是否启用 RAG、TopK、Score Threshold（或简化为三档：低/中/高）
      - 是否返回引用、是否显示检索片段
  - **引用与可追溯（Citations）**
    - 对齐 Open Notebook：回答卡片显示引用列表（文档名/页码/片段），点击可定位原文。
  - **异步任务可视化（Jobs UX）**
    - 文档上传/重处理/报告生成/工作流执行：前端统一显示为任务卡片（状态：queued/running/success/failed），支持重试/取消。
    - 任务完成后自动刷新知识库统计（文档数、分块数、向量数）。
  - **模型与参数管理 UX（与后端 Model Gateway 对齐）**
    - 模型下拉与“降级提示”（如 DeepSeek 不可用自动切 Qwen，UI 明确展示）。
    - Token/费用/耗时提示（先从指标/审计中抽取聚合值即可）。
  - **统一的“数据对话”体验（Text-to-SQL）**
    - SQL 面板：展示生成 SQL、执行耗时、返回行数、权限注入说明。
    - 图表面板：支持 VizSpec → ECharts 渲染（已有基础，补齐统一布局/交互）。
  - **工作流体验增强**
    - 右栏展示执行节点的输入/输出/耗时/错误（可回放）。
    - HUMAN 节点在 UI 侧提供审批入口与审计信息。
  - **视觉与交互一致性（Design System）**
    - 主题：支持明暗主题与紧凑/舒适密度；统一卡片/表格/按钮/状态标签样式。
    - Loading/Empty/Error：统一 Skeleton、空状态引导、错误重试。

- **与现有 FRONTEND_PLAN.md 的对齐方式**
  - 保留既定菜单结构（智能对话/知识库/数据对话/工作流/分析/报告/模型配置）。
  - 在“智能对话”与“数据对话/工作流”页面内部引入 Open Notebook 式布局（会话/主区/右侧上下文）。
  - 对 `FRONTEND_PLAN.md` 中的页面原型，补充：引用区、任务区、连接状态区、上下文控制区。

- **验收标准**
  - 新工作台页面满足：
    - 多知识库选择 + 可视化引用
    - 任务进度可追踪（至少 2 类：文档处理、报告/工作流）
    - 连接状态明确（ready/config 可见）
  - UI 对错误具有可恢复路径（重试/重新登录/切换模型/检查依赖）。

- **风险/回滚**
  - 以“新页面/新布局”方式并行上线（例如新增路由 `/bio-ai/workbench`），旧页面保留，按租户或开关灰度切换。
  - 复杂度控制：先落地“工作台 + 引用 + 任务卡片”，再逐步增强（快捷键、跨会话搜索、实时刷新等）。

---

## 6. 测试与验收策略（每个 Phase 必须落地）

- **契约测试（API Contract）**
  - 对 `/health`、`/config`、`/knowledge-bases/*`、`/chat`、`/data-chat/*`、`/workflow/*` 编写最小契约测试。
- **多租户测试（Mandatory）**
  - 同一请求在不同 `tenant_id` 下数据必须隔离（Qdrant/MySQL/文件）。
- **可靠性测试**
  - 模拟 Qdrant 写入失败、Java API 超时、LLM 超时，验证任务状态与错误信息。
- **性能与超时**
  - 明确各类请求的 timeout 策略（SSE/长任务/普通 CRUD）。

---

## 7. 里程碑交付节奏（建议）

- **M0（本周）**：Phase 0 完成（计划 + 测试基线）
- **M1（下周）**：Phase 1 完成（config/health/readiness）
- **M2（第 3-4 周）**：Phase 2 完成（统一 job/worker，文档处理与报告先落地）
- **M3（第 5-6 周）**：Phase 3+4 完成（模型网关 + 检索质量/引用）
- **M4（第 7-8 周）**：Phase 5+6 完成（Text-to-SQL 权限工程化 + Workflow 插件化）
- **M5（第 9-10 周）**：Phase 8 完成（UI 工作台/引用/任务/连接状态等体验升级，与 FRONTEND_PLAN 对齐）
- **M6（持续）**：Phase 7 运维与部署完善

---

## 8. 风险清单与应对

- **依赖升级风险（LangChain/LlamaIndex/OpenAI SDK）**
  - 采用“网关层”隔离变化；升级分批进行，避免一次性大改。
- **多租户数据泄露风险**
  - 强制 tenant_id 注入作为基础设施层的默认行为；加自动化测试兜底。
- **长任务导致资源耗尽**
  - Job 并发控制 + 队列长度保护 + 限流；必要时按租户配额。
- **与 Java 后端权限/数据权限不一致**
  - 将权限注入策略抽象为模块，并把审计作为强制产物；出现问题可通过 feature flag 回滚。

---

## 9. 非目标（明确不做）

- 不在本计划内重写现有 Java 后端权限体系。
- 不把 bio-ai-service 变成独立的 NotebookLM UI（Open Notebook 的三栏 UI 属于产品层；本计划只吸收其工程化与架构模式）。

