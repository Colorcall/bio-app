# Bio AI Service API 文档

## 概述

Bio AI Service 是生物多样性系统的AI微服务，提供：
- RAG智能问答
- 知识库管理
- 数据分析与报告
- 流式响应

**基础URL**: `/ai-api/v1`

## 认证

所有API（除健康检查外）需要Bearer Token认证：

```bash
curl -H "Authorization: Bearer {token}" http://localhost:8000/ai-api/v1/...
```

Token从主系统登录获取，存储在Redis中。

---

## 健康检查

### GET /health

检查服务健康状态。

**响应示例**:
```json
{
  "code": 0,
  "data": {
    "status": "healthy",
    "redis": "connected",
    "version": "0.1.0"
  },
  "msg": ""
}
```

### GET /health/auth

检查认证状态（需要Token）。

---

## 知识库管理

### POST /knowledge-bases

创建知识库。

**请求体**:
```json
{
  "name": "生物多样性知识库",
  "description": "包含物种信息和保护知识"
}
```

**响应**:
```json
{
  "code": 0,
  "data": {
    "id": "uuid",
    "name": "生物多样性知识库",
    "description": "包含物种信息和保护知识",
    "document_count": 0,
    "created_at": "2025-01-01T00:00:00"
  }
}
```

### GET /knowledge-bases

列出知识库。

### GET /knowledge-bases/{id}

获取知识库详情。

### PUT /knowledge-bases/{id}

更新知识库。

### DELETE /knowledge-bases/{id}

删除知识库。

### POST /knowledge-bases/{id}/documents

上传文档。

**请求**: `multipart/form-data`
- `file`: 文件（支持PDF、Word、Excel、TXT、Markdown）

**响应**:
```json
{
  "code": 0,
  "data": {
    "document_id": "uuid",
    "filename": "species.pdf",
    "status": "pending"
  }
}
```

### POST /knowledge-bases/{id}/documents/{doc_id}/process

处理文档（分割、向量化）。

### POST /knowledge-bases/{id}/search

搜索知识库。

**请求体**:
```json
{
  "query": "大熊猫的栖息地",
  "top_k": 5
}
```

**响应**:
```json
{
  "code": 0,
  "data": {
    "results": [
      {
        "content": "大熊猫主要栖息在...",
        "score": 0.92,
        "source": "species.pdf",
        "metadata": {}
      }
    ]
  }
}
```

---

## 对话

### POST /chat

发送对话消息。

**请求体**:
```json
{
  "message": "什么是生物多样性？",
  "knowledge_base_id": "uuid",  // 可选
  "conversation_id": "uuid",     // 可选，多轮对话
  "stream": true,                // 是否流式
  "use_rag": true,               // 是否使用RAG
  "top_k": 3,                    // 检索数量
  "temperature": 0.7,
  "max_tokens": 2048
}
```

**非流式响应**:
```json
{
  "code": 0,
  "data": {
    "conversation_id": "uuid",
    "message": {
      "role": "assistant",
      "content": "生物多样性是指..."
    },
    "sources": [...],
    "usage": {"prompt_tokens": 100, "completion_tokens": 200}
  }
}
```

**流式响应** (SSE):
```
data: {"type": "conversation", "metadata": {"conversation_id": "uuid"}}

data: {"type": "source", "source": {"filename": "doc.pdf", "score": 0.9}}

data: {"type": "delta", "content": "生物"}

data: {"type": "delta", "content": "多样性"}

data: {"type": "done", "metadata": {"total_chars": 100}}
```

### GET /conversations

列出会话。

### POST /conversations

创建会话。

### GET /conversations/{id}

获取会话详情（含消息历史）。

### DELETE /conversations/{id}

删除会话。

---

## 数据分析

### GET /analysis/quick

快速分析。

**参数**:
- `question`: 分析问题

**响应**:
```json
{
  "code": 0,
  "data": "根据数据分析，中国珍稀濒危动物包括..."
}
```

### GET /analysis/metrics

获取生物多样性指标。

**响应**:
```json
{
  "code": 0,
  "data": {
    "species_richness": 156,
    "shannon_index": 3.45,
    "simpson_index": 0.89,
    "evenness": 0.78,
    "total_individuals": 12500
  }
}
```

### POST /reports/generate

一键生成报告。

**请求体**:
```json
{
  "analysis_type": "species_distribution",
  "title": "物种分布分析报告",
  "include_charts": true,
  "include_ai_insights": true
}
```

**分析类型**:
- `species_distribution` - 物种分布分析
- `biodiversity_index` - 生物多样性指数
- `conservation_status` - 保护状况分析
- `habitat_assessment` - 栖息地评估
- `threat_analysis` - 威胁因素分析
- `custom` - 自定义分析

### GET /reports

列出报告。

### GET /reports/{id}

获取报告详情。

### GET /reports/{id}/html

获取HTML格式报告（可直接渲染）。

### DELETE /reports/{id}

删除报告。

### GET /analysis/species-distribution

预设：物种分布分析。

### GET /analysis/conservation-status

预设：保护状况分析。

---

## 监控

### GET /metrics

Prometheus格式指标。

```
# HELP ai_request_total Total AI API requests
# TYPE ai_request_total counter
ai_request_total{method="POST",endpoint="/chat",status="success"} 1234

# HELP ai_llm_call_total Total LLM API calls
# TYPE ai_llm_call_total counter
ai_llm_call_total{provider="deepseek",model="deepseek-chat",status="success"} 567
```

---

## 错误码

| 错误码 | 说明 |
|--------|------|
| 0 | 成功 |
| 401 | 未认证 |
| 403 | 无权限 |
| 1001 | 知识库错误 |
| 1002 | 文档处理错误 |
| 1003 | 对话错误 |
| 1004 | 分析错误 |
| 429 | 请求频率超限 |
| 500 | 服务器内部错误 |

---

## 限流

默认限制：60请求/分钟/用户

响应头：
- `X-RateLimit-Limit`: 限制数量
- `X-RateLimit-Remaining`: 剩余数量
- `X-RateLimit-Reset`: 重置时间

超限时返回 HTTP 429。

---

## 追踪

所有请求支持追踪ID：
- 请求时可传入 `X-Trace-ID` 头
- 响应会返回 `X-Trace-ID` 头
- 日志中包含追踪ID，便于排查问题
