# Phase 0 验收清单（Baseline & Risk Control）

> 目的：锁定 `bio-ai-service` 在升级前的**关键契约与行为**，确保后续 Phase 1+ 的重构/增强可控、可回滚。
>
> 原则：Phase 0 **不修改线上运行逻辑**，仅新增文档与测试。

---

## 1. API 契约（Contract）

### 1.1 统一响应格式（CommonResult）

- **所有非流式 API** 必须返回以下结构：
  - `code: int`
  - `msg: str`
  - `data: any | null`
- **成功**：`code == 0`
- **失败**：
  - HTTP 状态码：
    - 认证失败/无权限：`401/403`
    - 其它业务/校验错误：通常返回 `200`，通过 `code != 0` 表示失败
  - Body 必须仍是 CommonResult：`{"code": <error_code>, "msg": "...", "data": null}`

### 1.2 Health / Metrics 契约

- **GET** `/ai-api/v1/health`（无需认证）
  - 返回 `CommonResult`
  - `data.service == "bio-ai-service"`
  - `data.status` 可为 `healthy` 或 `degraded`
  - 不允许抛出异常导致 500

- **GET** `/ai-api/v1/metrics`（无需认证）
  - 返回 Prometheus 格式文本
  - 返回体应包含 `bio_ai_requests_total` 等关键指标名（至少一个）

### 1.3 Auth / Tenant 契约

- **GET** `/ai-api/v1/health/auth`
  - 无 token：必须返回 `401`
  - token 无效：必须返回 `401`
  - token 有效：返回 `200` + `CommonResult.code == 0`，并包含 `user_id/tenant_id`

- **GET** `/ai-api/v1/health/tenant`
  - 需要认证
  - 返回数据包含：
    - `tenant_id`（TenantContext 的当前值）
    - `from_token.tenant_id`（token 中 tenant_id）
  - **Token 优先级高于 Header tenant-id**（当前逻辑：Token > Header > 默认 1）

---

## 2. 多租户（Multi-tenancy）基线约束

### 2.1 TenantContext 行为

- 请求进入后：TenantMiddleware 必须设置 `TenantContext.tenant_id`
- 请求完成后：TenantContext 必须被清理（防止串租户）

### 2.2 存储隔离（本阶段仅定义约束，不做改造）

- **Qdrant**：所有写入 payload 必须包含 `tenant_id`；所有查询必须过滤 `tenant_id`
- **MySQL（bio_ai_* 表）**：所有查询/写入必须包含 `tenant_id`
- **文件（uploads）**：目录结构必须可按 tenant 分区或文件元数据可追溯 tenant

---

## 3. 可靠性与可回滚

### 3.1 可观测性

- 每个请求必须带 `X-Trace-ID`（若未提供则生成），并回写到响应头
- 错误必须可定位：日志中至少包含 endpoint、trace_id、tenant_id（若可得）

### 3.2 Feature Flags

- `settings` 中的 feature flags（如 `enable_model_routing`、`enable_schema_linking` 等）
  - 必须可通过环境变量切换
  - 默认值必须与当前线上行为一致

---

## 4. 测试基线（Phase 0 必须通过）

- `pytest tests/ -q` 必须通过
- 测试必须满足：
  - 不依赖真实 Redis / Qdrant / Java API
  - 通过 mock/patch 完成认证与依赖检查

---

## 5. 输出物（Phase 0 Deliverables）

- 本文档：`docs/PHASE0_ACCEPTANCE_CHECKLIST.md`
- Contract tests：`tests/test_phase0_contracts.py`

