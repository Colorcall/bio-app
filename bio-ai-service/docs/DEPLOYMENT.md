# Bio AI Service 部署指南

## 目录

1. [环境要求](#环境要求)
2. [快速部署](#快速部署)
3. [生产环境部署](#生产环境部署)
4. [Nginx配置](#nginx配置)
5. [与主系统集成](#与主系统集成)
6. [监控与运维](#监控与运维)
7. [故障排查](#故障排查)

---

## 环境要求

### 硬件要求

| 配置 | 最小 | 推荐 |
|------|------|------|
| CPU | 2核 | 4核+ |
| 内存 | 4GB | 8GB+ |
| 磁盘 | 20GB | 50GB+ |

### 软件要求

- Docker 20.10+
- Docker Compose 2.0+
- Nginx（可选，反向代理）

---

## 快速部署

### 1. 克隆代码

```bash
cd /path/to/BiodiveristySystem
git checkout ai-service
```

### 2. 配置环境变量

```bash
cd bio-ai-service/deploy
cp .env.prod.template .env.prod
vim .env.prod  # 编辑配置
```

关键配置：
```bash
# Redis（连接主系统Redis）
REDIS_HOST=your-redis-host

# Java后端
JAVA_HOST=your-java-host
JAVA_PORT=48080

# LLM API密钥
DEEPSEEK_API_KEY=sk-your-key

# CORS Allowlist（逗号分隔）
# 例：CORS_ALLOW_ORIGINS=http://localhost:5175,http://your-domain.com
CORS_ALLOW_ORIGINS=

# 多租户强制（默认已开启，若要关闭请显式设置 false）
ENFORCE_TENANT_HEADER=true
```

### 3. 启动服务

```bash
chmod +x start.sh
./start.sh start
```

### 4. 验证

```bash
./start.sh health
# 或
curl http://localhost:8000/ai-api/v1/health
```

---

## 生产环境部署

### Docker Compose 部署

```bash
# 构建镜像
./start.sh build

# 启动服务
./start.sh start

# 查看状态
./start.sh status

# 查看日志
./start.sh logs
```

### 单独部署（不使用Docker）

```bash
cd bio-ai-service

# 创建虚拟环境
python3 -m venv venv
source venv/bin/activate

# 安装依赖
pip install -r requirements.txt

# 配置环境变量
cp .env.sample .env
vim .env

# 启动服务
uvicorn app.main:app --host 0.0.0.0 --port 8000 --workers 4
```

### Systemd 服务

创建 `/etc/systemd/system/bio-ai-service.service`：

```ini
[Unit]
Description=Bio AI Service
After=network.target

[Service]
Type=simple
User=www-data
WorkingDirectory=/opt/bio-ai-service
Environment="PATH=/opt/bio-ai-service/venv/bin"
ExecStart=/opt/bio-ai-service/venv/bin/uvicorn app.main:app --host 0.0.0.0 --port 8000 --workers 4
Restart=always
RestartSec=10

[Install]
WantedBy=multi-user.target
```

```bash
sudo systemctl enable bio-ai-service
sudo systemctl start bio-ai-service
```

---

## Nginx配置

### 添加到现有配置

将 `deploy/nginx.conf` 内容添加到主系统的Nginx配置中：

```bash
# 编辑主配置
sudo vim /etc/nginx/conf.d/biodiversity.conf

# 在 server 块中添加 AI 服务配置
# （参考 deploy/nginx.conf）

# 测试配置
sudo nginx -t

# 重载配置
sudo nginx -s reload
```

### 完整示例

```nginx
server {
    listen 80;
    server_name your-domain.com;

    # 主系统前端
    location / {
        root /var/www/biodiversity;
        try_files $uri $uri/ /index.html;
    }

    # Java后端API
    location /admin-api/ {
        proxy_pass http://127.0.0.1:48080;
        # ...
    }

    # AI服务API（新增）
    location /ai-api/ {
        proxy_pass http://127.0.0.1:8000;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        
        # SSE支持
        proxy_set_header Connection '';
        proxy_buffering off;
        proxy_cache off;
        
        # 超时
        proxy_read_timeout 300s;
        client_max_body_size 50M;
    }
}
```

---

## 与主系统集成

### 认证集成

AI服务读取主系统Redis中的OAuth2 Token：

```
Key: oauth2_access_token:{token}
Value: {"userId":1,"tenantId":1,"userType":1,"expiresTime":"..."}
```

确保AI服务可以访问主系统的Redis实例。

### 数据集成

AI服务通过HTTP调用Java后端API获取数据：

```
GET /admin-api/biodiversity/species/list
GET /admin-api/biodiversity/survey/list
```

如果Java后端API不可用，AI服务会使用模拟数据。

### 前端集成

在前端调用AI服务：

```javascript
// 对话
const response = await fetch('/ai-api/v1/chat', {
  method: 'POST',
  headers: {
    'Authorization': `Bearer ${token}`,
    'Content-Type': 'application/json'
  },
  body: JSON.stringify({
    message: '什么是生物多样性？',
    stream: true
  })
});

// SSE流式响应
const reader = response.body.getReader();
while (true) {
  const { done, value } = await reader.read();
  if (done) break;
  // 处理chunk...
}
```

---

## 运行时配置与健康探针（Phase 1）

### 配置端点

访问 `http://localhost:8000/ai-api/v1/config` 获取运行时配置：

```bash
curl http://localhost:8000/ai-api/v1/config
```

响应示例：
```json
{
  "code": 0,
  "msg": "",
  "data": {
    "version": "1.0.0",
    "build_time": "2026-01-02T10:00:00",
    "git_commit": "abc1234",
    "features": {
      "enable_dept_permission": true,
      "enable_bi_analyze": true,
      "enable_schema_linking": true,
      "enable_model_routing": true
    },
    "deps": {
      "redis": {"name": "redis", "status": "ok", "latency_ms": 1.5},
      "mysql": {"name": "mysql", "status": "ok", "latency_ms": 3.2},
      "qdrant": {"name": "qdrant", "status": "ok", "latency_ms": 2.1},
      "java_api": {"name": "java_api", "status": "ok", "latency_ms": 15.0}
    }
  }
}
```

### Kubernetes 健康探针

| 端点 | 用途 | 说明 |
|------|------|------|
| `/ai-api/v1/health/live` | Liveness Probe | 仅检查进程存活，不检查依赖 |
| `/ai-api/v1/health/ready` | Readiness Probe | 检查关键依赖（Redis）是否可用 |

Kubernetes 配置示例：
```yaml
livenessProbe:
  httpGet:
    path: /ai-api/v1/health/live
    port: 8000
  initialDelaySeconds: 5
  periodSeconds: 10

readinessProbe:
  httpGet:
    path: /ai-api/v1/health/ready
    port: 8000
  initialDelaySeconds: 10
  periodSeconds: 5
```

### 环境变量（完整列表）

| 变量名 | 说明 | 默认值 |
|--------|------|--------|
| `SERVICE_HOST` | 服务监听地址 | `0.0.0.0` |
| `SERVICE_PORT` | 服务监听端口 | `8000` |
| `DEBUG` | 调试模式 | `false` |
| `OAUTH_REDIS_URL` | OAuth2 Token Redis URL | `redis://localhost:6379/0` |
| `JAVA_API_BASE` | Java 后端 API 基础 URL | `http://localhost:48080` |
| `QDRANT_HOST` | Qdrant 向量库地址 | `localhost` |
| `QDRANT_PORT` | Qdrant 向量库端口 | `6333` |
| `BIO_AI_DB_URL` | 元数据库 MySQL URL | `mysql+pymysql://root:123456@127.0.0.1:3306/ruoyi-vue-pro` |
| `DEEPSEEK_API_KEY` | DeepSeek API 密钥 | - |
| `DEEPSEEK_API_BASE` | DeepSeek API 基础 URL | `https://api.deepseek.com` |
| `QWEN_API_KEY` | 通义千问 API 密钥 | - |
| `EMBEDDING_MODEL` | 嵌入模型名称 | `BAAI/bge-small-zh-v1.5` |
| `LOG_LEVEL` | 日志级别 | `INFO` |
| `RATE_LIMIT` | 限流（请求/分钟） | `60` |
| `BUILD_TIME` | 构建时间（可选） | `unknown` |
| `GIT_COMMIT` | Git 提交 ID（可选） | 自动检测 |

### Feature Flags

| 变量名 | 说明 | 默认值 |
|--------|------|--------|
| `ENABLE_DEPT_PERMISSION` | 启用部门权限注入 | `true` |
| `ENABLE_BI_ANALYZE` | 启用 BI 分析输出 | `true` |
| `ENABLE_SCHEMA_LINKING` | 启用 Schema Linking | `true` |
| `ENABLE_MODEL_ROUTING` | 启用模型路由 | `true` |

---

## 统一后台任务系统（Phase 2）

### Job API

Phase 2 引入统一后台任务系统（Job），用于执行「重/慢/易失败」的操作，避免阻塞请求线程。

Job 相关端点：

| 端点 | 方法 | 用途 |
|------|------|------|
| `/ai-api/v1/jobs` | POST | 创建 Job（立即返回 `job_id`） |
| `/ai-api/v1/jobs/{job_id}` | GET | 获取 Job 状态/进度/结果 |
| `/ai-api/v1/jobs` | GET | 列表查询（可按 `type/status` 过滤） |
| `/ai-api/v1/jobs/{job_id}/cancel` | POST | 取消 Job（best-effort） |
| `/ai-api/v1/jobs/{job_id}/retry` | POST | 重试 Job（failed/canceled -> pending） |

创建 Job 示例：

```bash
curl -X POST http://localhost:8000/ai-api/v1/jobs \
  -H "Authorization: Bearer ${TOKEN}" \
  -H "Content-Type: application/json" \
  -d '{"type":"document_process","payload":{"doc_id":"xxx"}}'
```

轮询 Job 状态示例：

```bash
curl http://localhost:8000/ai-api/v1/jobs/${JOB_ID} \
  -H "Authorization: Bearer ${TOKEN}"
```

### 文档异步处理

`POST /ai-api/v1/knowledge-bases/{kb_id}/documents/async` 已切换为 Job 模式：

- 会返回 `job_id`
- 同时为了兼容旧调用方，仍返回 `task_id`（值等于 `job_id`）
- 旧的 `/ai-api/v1/tasks/{task_id}` 查询端点仍可用（内部映射到 Job 查询）

---

## 模型网关与多 Provider 抽象（Phase 3）

Phase 3 引入 `ModelGateway` 作为统一入口，支持多 Provider（DeepSeek/Qwen/Mock）路由与自动降级。

### 路由策略

- 通过 `app/core/model_router.py` 的 `ModelRouter` 做任务类型路由（例如 `text2sql`/`chat`）
- 网关按「主模型 + fallback」顺序尝试调用
- Provider 调用失败自动降级

### Feature Flag

通过环境变量/配置 `ENABLE_MODEL_ROUTING` 控制是否启用新网关：

- `true`：`get_llm_manager()` 使用网关实现（不需要改业务代码）
- `false`：回退到原有 `LLMManager` 逻辑

---

## 知识库与检索质量升级（Phase 4）

Phase 4 强化了知识库文档处理的可追溯性与前端可展示能力。

### Chunking 策略升级

- 按文档类型差异化分割：
  - PDF：保留页面分隔符，启用 page-aware 分割
  - Word：段落/句子优先
  - Excel/CSV：按行/单元格分隔符优先
- 每个 chunk 元数据写入 `start_char` / `end_char`，便于定位引用位置

### 向量 payload 强制字段

向量入库时强制写入并可用于检索过滤：

- `tenant_id`
- `kb_id` / `knowledge_base_id`
- `doc_id` / `document_id`
- `chunk_id`

### 引用（citations）结构

RAG sources 会返回结构化字段，便于前端渲染引用：

- `chunk_id`
- `chunk_index`
- `start_char` / `end_char`
- `document_id`
- `filename`

### 增量更新（去重/复用）

同一知识库内上传同名文件且内容完全一致时，将复用已有文档记录（避免重复入库）。

---

## 监控与运维

### Prometheus指标

访问 `http://localhost:8000/ai-api/v1/metrics` 获取指标。

关键指标：
- `ai_request_total` - 请求总数
- `ai_request_latency_seconds` - 请求延迟
- `ai_llm_call_total` - LLM调用次数
- `ai_llm_tokens_total` - Token使用量

### 日志

```bash
# 查看实时日志
./start.sh logs

# 或直接查看
docker logs -f bio-ai-service
```

日志格式（JSON）：
```json
{
  "timestamp": "2025-01-01T00:00:00",
  "level": "INFO",
  "message": "Request completed",
  "trace_id": "abc123",
  "tenant_id": 1,
  "user_id": 1
}
```

### 健康检查

```bash
# 命令行
./start.sh health

# HTTP
curl http://localhost:8000/ai-api/v1/health
```

---

## 故障排查

### 服务无法启动

1. 检查端口占用：
   ```bash
   lsof -i :8000
   ```

2. 检查Docker日志：
   ```bash
   docker logs bio-ai-service
   ```

3. 检查环境变量：
   ```bash
   docker exec bio-ai-service env | grep -E "REDIS|JAVA"
   ```

### 认证失败

1. 检查Redis连接：
   ```bash
   docker exec bio-ai-service python -c "import redis; r=redis.from_url('redis://...'); print(r.ping())"
   ```

2. 检查Token格式：
   ```bash
   redis-cli GET "oauth2_access_token:your-token"
   ```

### LLM调用失败

1. 检查API Key：
   ```bash
   curl https://api.deepseek.com/v1/models -H "Authorization: Bearer $DEEPSEEK_API_KEY"
   ```

2. 查看错误日志：
   ```bash
   ./start.sh logs | grep -i error
   ```

### 性能问题

1. 检查资源使用：
   ```bash
   docker stats bio-ai-service
   ```

2. 调整Worker数量：
   ```yaml
   # docker-compose.prod.yml
   command: uvicorn app.main:app --host 0.0.0.0 --port 8000 --workers 4
   ```

---

## Phase 7: 部署与运维升级

### Docker Compose Profiles

Phase 7 引入 Docker Compose profiles 支持不同环境配置：

```bash
# 默认模式（bio-ai + qdrant）
docker compose up -d

# 开发模式（包含独立 Redis/MySQL）
docker compose --profile dev up -d

# 生产模式（优化配置 + 资源限制）
docker compose --profile prod up -d
```

### 启动自检（Startup Self-Check）

服务启动时自动执行依赖健康检查，并在控制台输出检查结果：

```
╔══════════════════════════════════════════════════════════════════╗
║                    Bio AI Service Startup                        ║
╠══════════════════════════════════════════════════════════════════╣
║  Service:    bio-ai-service                                      ║
║  Version:    1.0.0                                               ║
║  Time:       2026-01-03T15:00:00                                 ║
╚══════════════════════════════════════════════════════════════════╝

┌─────────────────────────────────────────────────────────────────┐
│                    Dependency Health Check                       │
├──────────────┬──────────┬────────────┬───────────────────────────┤
│ Dependency   │ Status   │ Latency    │ Message                   │
├──────────────┼──────────┼────────────┼───────────────────────────┤
│ redis        │ ✓ ok     │ 1.5ms      │ Connected                 │
│ mysql        │ ✓ ok     │ 3.2ms      │ Connected                 │
│ qdrant       │ ✓ ok     │ 2.1ms      │ Connected                 │
│ java_api     │ ✓ ok     │ 15.0ms     │ Connected                 │
└──────────────┴──────────┴────────────┴───────────────────────────┘
```

通过环境变量控制：
```bash
STARTUP_CHECK=true   # 启用（默认）
STARTUP_CHECK=false  # 禁用
```

### Java 后端依赖关系检查清单

在部署 bio-ai-service 前，确保 Java 后端满足以下条件：

| 检查项 | 端点/配置 | 预期结果 |
|--------|-----------|----------|
| 后端健康 | `GET /actuator/health` | `{"status":"UP"}` |
| Redis 可用 | `redis-cli ping` | `PONG` |
| OAuth Token 格式 | `GET oauth2_access_token:{token}` | 包含 `userId`, `tenantId` |
| 数据权限接口 | `GET /system/bio-ai/data-permission/dept-ids` | 返回用户权限范围 |
| MySQL 连接 | `SELECT 1` | 成功执行 |

验证命令：
```bash
# 检查 Java 后端
curl http://localhost:48080/actuator/health

# 检查数据权限接口（需要 Token）
curl -H "Authorization: Bearer ${TOKEN}" \
     http://localhost:48080/system/bio-ai/data-permission/dept-ids
```

### 反向代理 SSE 必备配置

SSE (Server-Sent Events) 用于流式响应，需要特殊的 Nginx 配置：

```nginx
location /ai-api/ {
    proxy_pass http://127.0.0.1:8000;
    proxy_http_version 1.1;
    
    # 必须：禁用缓冲
    proxy_buffering off;
    proxy_cache off;
    
    # 必须：保持长连接
    proxy_set_header Connection '';
    chunked_transfer_encoding on;
    
    # 必须：禁用 X-Accel-Buffering
    proxy_set_header X-Accel-Buffering no;
    
    # 必须：足够长的超时时间
    proxy_read_timeout 300s;
    proxy_send_timeout 300s;
    
    # 可选：传递客户端信息
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_set_header X-Forwarded-Proto $scheme;
}
```

**关键配置说明**：

| 配置项 | 作用 | 缺失后果 |
|--------|------|----------|
| `proxy_buffering off` | 禁用响应缓冲 | SSE 数据积压，无法实时推送 |
| `Connection ''` | 清除 Connection header | 连接过早关闭 |
| `X-Accel-Buffering no` | 禁用 Nginx 内部缓冲 | 同上 |
| `proxy_read_timeout 300s` | 延长读取超时 | 长对话中断 |

### 多租户 Header/Token 规范

bio-ai-service 支持两种多租户识别方式：

#### 1. Token 方式（推荐）

通过 OAuth2 Token 中的 `tenantId` 字段识别租户：

```bash
curl -X POST http://localhost:8000/ai-api/v1/chat \
  -H "Authorization: Bearer ${TOKEN}" \
  -H "Content-Type: application/json" \
  -d '{"message": "hello"}'
```

Token 在 Redis 中的结构：
```json
{
  "userId": 1,
  "tenantId": 1,
  "userType": 1,
  "expiresTime": "2026-01-03T23:59:59"
}
```

#### 2. Header 方式（开发/测试）

通过 HTTP Header 传递租户 ID：

```bash
curl -X POST http://localhost:8000/ai-api/v1/chat \
  -H "tenant-id: 1" \
  -H "Content-Type: application/json" \
  -d '{"message": "hello"}'
```

**优先级**：Token > Header > 默认值 (1)

#### 租户隔离检查

验证租户隔离是否正确：

```bash
# 获取当前租户上下文
curl -H "Authorization: Bearer ${TOKEN}" \
     http://localhost:8000/ai-api/v1/health/tenant

# 预期响应
{
  "code": 0,
  "data": {
    "tenant_id": 1,
    "user_id": 100,
    "from_token": {"tenant_id": 1, "user_id": 100}
  }
}
```

### 增强的健康探针

Phase 7 增强了 `/health/ready` 端点，检查所有关键依赖：

```bash
curl http://localhost:8000/ai-api/v1/health/ready
```

响应示例：
```json
{
  "code": 0,
  "data": {
    "status": "ok",
    "deps": {
      "redis": "ok",
      "mysql": "ok",
      "qdrant": "ok",
      "java_api": "ok"
    }
  }
}
```

**Ready 判定规则**：
- `status: ok` — Redis 和 MySQL 均可用
- `status: fail` — Redis 或 MySQL 不可用

---

## 更新部署

```bash
# 拉取最新代码
git pull

# 重新构建
./start.sh build

# 重启服务
./start.sh restart

# 验证
./start.sh health
```
