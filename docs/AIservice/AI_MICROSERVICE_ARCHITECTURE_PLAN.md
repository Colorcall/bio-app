# 生物多样性AI系统 - 微服务架构方案

## 📋 方案概述

采用**独立Python AI服务 + 复用Java认证系统**的微服务架构，充分利用Python AI生态的成熟优势，同时保持现有系统的用户管理和多租户能力。

### 核心思路

```
┌─────────────────────────────────────────────────────────────────────────┐
│                           前端 (Vue3)                                    │
│         现有管理后台 + 新增AI模块页面                                      │
└─────────────────────────────────────────────────────────────────────────┘
                    │                           │
                    ▼                           ▼
┌───────────────────────────────┐   ┌───────────────────────────────────┐
│   Java Backend (Spring Boot)   │   │   Python AI Service (FastAPI)     │
│   - 用户认证 (OAuth2 Token in Redis) │◀──│   - 知识库管理                     │
│   - 多租户管理                 │   │   - RAG检索增强                    │
│   - 权限控制                   │   │   - LLM对话                        │
│   - 业务数据API                │──▶│   - 报告生成                        │
│   端口: 48080                  │   │   端口: 8000                       │
└───────────────────────────────┘   └───────────────────────────────────┘
         │                                      │
         ▼                                      ▼
┌───────────────────────────────┐   ┌───────────────────────────────────┐
│        MySQL (业务数据)        │   │      向量数据库 (Qdrant/Milvus)   │
│   - 用户/租户/权限             │   │   - 知识库向量                     │
│   - 生物多样性数据             │   │   - 文档嵌入                       │
└───────────────────────────────┘   └───────────────────────────────────┘
```

---

## 🛠️ 技术栈选型

### Python AI 服务

| 组件 | 选型 | 理由 |
|------|------|------|
| **Web框架** | FastAPI | 高性能、异步支持、自动文档 |
| **LLM框架** | LangChain | 生态成熟、组件丰富 |
| **RAG引擎** | LlamaIndex | 专业RAG、多数据源支持 |
| **向量数据库** | Qdrant | 性能好、部署简单、支持过滤 |
| **文档处理** | Unstructured | 多格式、OCR支持 |
| **LLM模型** | DeepSeek/Qwen2 | 中文能力强、性价比高 |

### 集成方案（更新）

| 功能 | 实现方式 |
|------|----------|
| **认证** | Python服务共享读取Java的OAuth2 Access Token（Redis中的`oauth2_access_token:{token}`），或调用Java验证接口；保留对JWT的兼容封装以便未来切换 |
| **租户隔离** | 向量数据库按tenant_id分区 + 代码层强制过滤装饰器 |
| **业务数据访问** | Python调用Java API获取物种数据（带Authorization与tenant-id） |
| **前端集成** | Nginx统一路由，`/ai-api` → Python服务，透传Authorization与tenant-id |
| **响应格式** | Python统一使用CommonResult包装，错误码对齐Java |
| **流式接口** | 对话/报告生成支持SSE或WebSocket，便于前端实时渲染 |
| **限流与熔断** | 入口限流 + 调用LLM/Java API时的超时、重试、熔断 |
| **可观察性** | 统一JSON日志、Prometheus指标、Trace上下文 |
| **成本控制** | LLM请求配额、长度截断、模型分级（便宜模型优先，必要时回退） |

---

## 📁 项目结构设计

```
BiodiveristySystem/
├── yudao-server/                    # 现有Java后端
├── yudao-module-system/             # 用户/租户/权限
├── yudao-module-bio/                # 生物多样性数据
├── yudao-ui/                        # 前端
│   └── yudao-ui-admin-vue3/
│       └── src/views/ai/            # 新增AI模块页面
│
└── bio-ai-service/                  # 🆕 Python AI 服务
    ├── app/
    │   ├── __init__.py
    │   ├── main.py                  # FastAPI 入口
    │   ├── config.py                # 配置管理
    │   │
    │   ├── api/                     # API路由
    │   │   ├── __init__.py
    │   │   ├── chat.py              # AI对话接口
    │   │   ├── knowledge.py         # 知识库管理
    │   │   ├── analysis.py          # 数据分析
    │   │   ├── report.py            # 报告生成
    │   │   ├── data_chat.py         # 🆕 数据对话(Text-to-SQL)
    │   │   ├── datasource.py        # 🆕 数据源管理
    │   │   └── workflow.py          # 🆕 工作流API
    │   │
    │   ├── core/                    # 核心功能
    │   │   ├── __init__.py
    │   │   ├── auth.py              # JWT验证(复用Java)
    │   │   ├── tenant.py            # 多租户处理
    │   │   └── llm.py               # LLM客户端
    │   │
    │   ├── rag/                     # RAG引擎
    │   │   ├── __init__.py
    │   │   ├── indexer.py           # 文档索引
    │   │   ├── retriever.py         # 向量检索
    │   │   └── chain.py             # RAG链
    │   │
    │   ├── knowledge/               # 知识库
    │   │   ├── __init__.py
    │   │   ├── loader.py            # 文档加载
    │   │   ├── splitter.py          # 文档分割
    │   │   └── embedder.py          # 向量嵌入
    │   │
    │   ├── text2sql/                # 🆕 Text-to-SQL模块
    │   │   ├── __init__.py
    │   │   ├── schema_extractor.py  # 数据库Schema提取
    │   │   ├── sql_generator.py     # SQL生成器
    │   │   ├── sql_validator.py     # SQL安全校验
    │   │   ├── sql_executor.py      # SQL执行器(只读)
    │   │   └── result_interpreter.py # 结果解释器
    │   │
    │   ├── datasource/              # 🆕 数据源模块
    │   │   ├── __init__.py
    │   │   ├── connection_manager.py # 连接管理
    │   │   ├── mysql_connector.py   # MySQL连接器
    │   │   ├── postgresql_connector.py # PostgreSQL连接器
    │   │   └── models.py            # 数据源模型
    │   │
    │   ├── workflow/                # 🆕 Agent工作流模块
    │   │   ├── __init__.py
    │   │   ├── models.py            # 工作流模型定义
    │   │   ├── engine.py            # 工作流执行引擎
    │   │   ├── tools.py             # 内置工具库
    │   │   └── templates.py         # 预置工作流模板
    │   │
    │   ├── services/                # 业务服务
    │   │   ├── __init__.py
    │   │   ├── chat_service.py      # 对话服务
    │   │   ├── report_service.py    # 报告服务
    │   │   └── bio_data_service.py  # 生物数据服务
    │   │
    │   └── models/                  # 数据模型
    │       ├── __init__.py
    │       ├── schemas.py           # Pydantic模型
    │       └── database.py          # 数据库连接
    │
    ├── tests/                       # 测试
    ├── scripts/                     # 脚本
    │   ├── sync_bio_data.py         # 同步生物数据到向量库
    │   └── setup_qdrant.py          # 初始化向量数据库
    │
    ├── requirements.txt             # Python依赖
    ├── Dockerfile                   # Docker构建
    ├── docker-compose.yml           # 服务编排
    └── README.md                    # 说明文档
```

---

## 🔐 认证集成方案

### 认证策略（与现网保持一致）

- **事实标准**：Java使用 OAuth2 Access Token（UUID）存储于 Redis：`oauth2_access_token:{token}`
- **Python读取**：直接读 Redis 解析 JSON（包含 userId/tenantId/expiresTime），或调用 Java 验证接口兜底
- **兼容JWT**：保留 JWT 验证代码路径，便于未来升级切换

```python
# app/core/auth.py (OAuth2 Token via Redis)
import redis, json
from datetime import datetime
from fastapi import Depends, HTTPException
from fastapi.security import HTTPBearer

security = HTTPBearer()
redis_client = redis.from_url(os.getenv("OAUTH_REDIS_URL", "redis://localhost:6379/0"))

class TokenPayload:
    def __init__(self, data: dict, raw: str):
        self.raw_token = raw
        self.user_id = data.get("userId")
        self.tenant_id = data.get("tenantId")
        self.user_type = data.get("userType")
        self.expires_time = data.get("expiresTime")

def _parse_expires(expires):
    if not expires:
        return None
    if isinstance(expires, list):
        return datetime(*expires[:6])
    return datetime.fromisoformat(str(expires).replace("Z", "+00:00"))

async def verify_token(credentials = Depends(security)) -> TokenPayload:
    token = credentials.credentials.removeprefix("Bearer ").strip()
    data_raw = redis_client.get(f"oauth2_access_token:{token}")
    if not data_raw:
        raise HTTPException(status_code=401, detail="Token不存在或已过期")
    data = json.loads(data_raw)
    expires = _parse_expires(data.get("expiresTime"))
    if expires and expires < datetime.utcnow():
        raise HTTPException(status_code=401, detail="Token已过期")
    payload = TokenPayload(data, raw=token)
    return payload
```

### 租户数据隔离

```python
# app/core/tenant.py
from qdrant_client import QdrantClient
from qdrant_client.models import Filter, FieldCondition, MatchValue

class TenantAwareVectorStore:
    """多租户向量存储"""
    
    def __init__(self, client: QdrantClient, collection_name: str):
        self.client = client
        self.collection_name = collection_name
    
    def search(self, query_vector: list, tenant_id: int, top_k: int = 5):
        """按租户ID过滤搜索"""
        return self.client.search(
            collection_name=self.collection_name,
            query_vector=query_vector,
            query_filter=Filter(
                must=[
                    FieldCondition(
                        key="tenant_id",
                        match=MatchValue(value=tenant_id)
                    )
                ]
            ),
            limit=top_k
        )
    
    def add_document(self, doc_id: str, vector: list, metadata: dict, tenant_id: int):
        """添加文档时带上租户ID"""
        metadata["tenant_id"] = tenant_id
        self.client.upsert(
            collection_name=self.collection_name,
            points=[{
                "id": doc_id,
                "vector": vector,
                "payload": metadata
            }]
        )
```

---

## 🚀 核心功能实现

### 1. RAG知识库对话（租户隔离 + 流式可选）

```python
# app/rag/chain.py
from langchain.chains import RetrievalQA
from langchain_community.llms import OpenAI
from langchain_community.vectorstores import Qdrant
from langchain.prompts import PromptTemplate

BIO_PROMPT = PromptTemplate(
    template="""你是一个专业的生物多样性领域AI助手。
基于以下知识库内容回答用户问题。如果无法从知识库找到答案，请明确说明。

知识库内容：
{context}

用户问题：{question}

请给出专业、准确的回答：""",
    input_variables=["context", "question"]
)

class BioRAGChain:
    def __init__(self, vectorstore, llm):
        self.qa_chain = RetrievalQA.from_chain_type(
            llm=llm,
            chain_type="stuff",
            retriever=vectorstore.as_retriever(search_kwargs={"k": 5}),
            chain_type_kwargs={"prompt": BIO_PROMPT}
        )
    
    async def ask(self, question: str, tenant_id: int) -> str:
        # 设置租户过滤
        self.qa_chain.retriever.search_kwargs["filter"] = {
            "tenant_id": tenant_id
        }
        return await self.qa_chain.arun(question)
```

### 2. 文档处理与索引（限流 + 大文件策略）

```python
# app/knowledge/loader.py
from unstructured.partition.auto import partition
from langchain.text_splitter import RecursiveCharacterTextSplitter
from langchain_community.embeddings import HuggingFaceEmbeddings

class DocumentProcessor:
    def __init__(self):
        self.text_splitter = RecursiveCharacterTextSplitter(
            chunk_size=1000,
            chunk_overlap=200,
            separators=["\n\n", "\n", "。", "！", "？", "；", " "]
        )
        self.embeddings = HuggingFaceEmbeddings(
            model_name="BAAI/bge-small-zh-v1.5"  # 中文嵌入模型
        )
    
    async def process_file(self, file_path: str, tenant_id: int) -> list:
        """处理文件并返回向量化的文档块"""
        # 使用Unstructured解析文件
        elements = partition(filename=file_path)  # 可在上传前做大小与类型校验
        text = "\n".join([str(el) for el in elements])
        
        # 分割文本
        chunks = self.text_splitter.split_text(text)
        
        # 生成向量
        vectors = self.embeddings.embed_documents(chunks)
        
        return [
            {
                "text": chunk,
                "vector": vector,
                "metadata": {
                    "source": file_path,
                    "tenant_id": tenant_id
                }
            }
            for chunk, vector in zip(chunks, vectors)
        ]
```

### 3. 生物数据智能分析（多路并发 + 断路保护）

```python
# app/services/bio_data_service.py
import httpx
from typing import Optional

class BioDataService:
    """调用Java后端获取生物数据"""
    
    def __init__(self, java_api_base: str):
        self.base_url = java_api_base
        self.client = httpx.AsyncClient(timeout=30.0)
    
    async def get_species_stats(self, token: str, tenant_id: int) -> dict:
        """获取物种统计数据"""
        headers = {
            "Authorization": f"Bearer {token}",
            "tenant-id": str(tenant_id)
        }
        
        # 并行获取多种数据
        async with httpx.AsyncClient() as client:
            plants_resp = await client.get(
                f"{self.base_url}/admin-api/bio/plants/list",
                headers=headers
            )
            animals_resp = await client.get(
                f"{self.base_url}/admin-api/bio/animals/list",
                headers=headers
            )
            
        return {
            "plants": plants_resp.json().get("data", []),
            "animals": animals_resp.json().get("data", []),
        }
    
    async def analyze_with_llm(self, data: dict, question: str, llm) -> str:
        """使用LLM分析生物数据"""
        prompt = f"""
        你是一个生物多样性数据分析专家。以下是当前的物种数据：
        
        植物种类：{len(data['plants'])}种
        动物种类：{len(data['animals'])}种
        
        详细数据：
        {data}
        
        用户问题：{question}
        
        请基于数据进行专业分析：
        """
        return await llm.agenerate([prompt])
```

### 4. 报告自动生成（审计与留痕）

---

## 🛡️ 工程与运行保障

- **接口版本化**：所有Python端口以 `/ai-api/v1/...` 开头，便于迭代
- **限流与熔断**：入口限流（FastAPI中间件）+ httpx超时/重试 + 访问LLM/Java API的熔断器（如 tenacity/pybreaker）
- **任务异步化**：文档解析与向量入库通过 Celery/RQ 队列，前台仅返回任务ID，后台异步写入
- **文件安全**：上传大小限制、MIME/后缀白名单、可选杀毒（ClamAV）与敏感词/PII脱敏
- **流式输出**：对话与长报告支持 SSE/WebSocket，前端可实时渲染
- **观测与追踪**：JSON日志（含trace_id、tenant_id、user_id），Prometheus指标，OpenTelemetry Trace
- **成本控制**：Prompt截断、Token预算、优先使用便宜模型（DeepSeek/Qwen2），失败时回退更便宜模型
- **数据同步策略**：生物数据读取通过 Java API（不直接写核心表）；向量库定期全量/增量同步脚本
- **安全隔离**：AI自有表以 `ai_` 前缀，核心业务表仅读；向量库 payload 强制写入 `tenant_id`

```python
# app/services/report_service.py
from jinja2 import Environment, FileSystemLoader
from weasyprint import HTML
import datetime

class ReportGenerator:
    def __init__(self, template_dir: str):
        self.env = Environment(loader=FileSystemLoader(template_dir))
    
    async def generate_biodiversity_report(
        self,
        bio_data: dict,
        ai_analysis: str,
        tenant_id: int
    ) -> bytes:
        """生成生物多样性调查报告PDF"""
        template = self.env.get_template("biodiversity_report.html")
        
        html_content = template.render(
            report_date=datetime.datetime.now().strftime("%Y-%m-%d"),
            plant_count=len(bio_data.get("plants", [])),
            animal_count=len(bio_data.get("animals", [])),
            plants=bio_data.get("plants", []),
            animals=bio_data.get("animals", []),
            ai_analysis=ai_analysis,
            protected_species=self._filter_protected(bio_data)
        )
        
        # 生成PDF
        pdf = HTML(string=html_content).write_pdf()
        return pdf
    
    def _filter_protected(self, bio_data: dict) -> list:
        """筛选保护物种"""
        protected = []
        for plant in bio_data.get("plants", []):
            if plant.get("protection_level"):
                protected.append({
                    "name": plant["chinese_name"],
                    "type": "植物",
                    "level": plant["protection_level"]
                })
        for animal in bio_data.get("animals", []):
            if animal.get("protection_level"):
                protected.append({
                    "name": animal["chinese_name"],
                    "type": "动物",
                    "level": animal["protection_level"]
                })
        return protected
```

---

## 🌐 API设计

### FastAPI 主入口

```python
# app/main.py
from fastapi import FastAPI, Depends
from fastapi.middleware.cors import CORSMiddleware
from app.api import chat, knowledge, analysis, report
from app.core.auth import verify_token

app = FastAPI(
    title="Bio AI Service",
    description="生物多样性AI智能服务",
    version="1.0.0"
)

# CORS配置
app.add_middleware(
    CORSMiddleware,
    allow_origins=["http://localhost:5175", "http://localhost:5174"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# 注册路由
app.include_router(chat.router, prefix="/ai-api/chat", tags=["AI对话"])
app.include_router(knowledge.router, prefix="/ai-api/knowledge", tags=["知识库"])
app.include_router(analysis.router, prefix="/ai-api/analysis", tags=["数据分析"])
app.include_router(report.router, prefix="/ai-api/report", tags=["报告生成"])

@app.get("/ai-api/health")
async def health_check():
    return {"status": "healthy", "service": "bio-ai"}
```

### API接口设计

```python
# app/api/chat.py
from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel
from app.core.auth import verify_token, TokenPayload
from app.rag.chain import BioRAGChain

router = APIRouter()

class ChatRequest(BaseModel):
    message: str
    knowledge_ids: list[int] = []  # 可选择知识库

class ChatResponse(BaseModel):
    answer: str
    sources: list[dict] = []

@router.post("/", response_model=ChatResponse)
async def chat(
    request: ChatRequest,
    token: TokenPayload = Depends(verify_token)
):
    """AI对话接口"""
    # 使用租户ID进行数据隔离
    answer = await rag_chain.ask(
        question=request.message,
        tenant_id=token.tenant_id,
        knowledge_ids=request.knowledge_ids
    )
    return ChatResponse(answer=answer, sources=[])


# app/api/knowledge.py
from fastapi import APIRouter, Depends, UploadFile, File
from app.core.auth import verify_token, TokenPayload

router = APIRouter()

@router.post("/upload")
async def upload_document(
    file: UploadFile = File(...),
    knowledge_id: int = None,
    token: TokenPayload = Depends(verify_token)
):
    """上传文档到知识库"""
    # 处理文件并向量化
    result = await doc_processor.process_file(
        file=file,
        tenant_id=token.tenant_id,
        knowledge_id=knowledge_id
    )
    return {"status": "success", "chunks": len(result)}

@router.get("/list")
async def list_knowledge_bases(
    token: TokenPayload = Depends(verify_token)
):
    """获取当前租户的知识库列表"""
    return await knowledge_service.list_by_tenant(token.tenant_id)


# app/api/report.py
from fastapi import APIRouter, Depends
from fastapi.responses import StreamingResponse

router = APIRouter()

@router.post("/generate")
async def generate_report(
    report_type: str = "biodiversity",
    token: TokenPayload = Depends(verify_token)
):
    """生成并下载报告"""
    # 获取生物数据
    bio_data = await bio_service.get_species_stats(
        token=token.raw_token,
        tenant_id=token.tenant_id
    )
    
    # AI分析
    analysis = await llm.analyze(bio_data)
    
    # 生成PDF
    pdf_bytes = await report_generator.generate_biodiversity_report(
        bio_data=bio_data,
        ai_analysis=analysis,
        tenant_id=token.tenant_id
    )
    
    return StreamingResponse(
        io.BytesIO(pdf_bytes),
        media_type="application/pdf",
        headers={"Content-Disposition": "attachment; filename=report.pdf"}
    )
```

---

## 🐳 部署配置

### Docker Compose

```yaml
# bio-ai-service/docker-compose.yml
version: '3.8'

services:
  bio-ai:
    build: .
    ports:
      - "8000:8000"
    environment:
      - JWT_SECRET=${JWT_SECRET}
      - JAVA_API_BASE=http://host.docker.internal:48080
      - QDRANT_HOST=qdrant
      - QDRANT_PORT=6333
      - DEEPSEEK_API_KEY=${DEEPSEEK_API_KEY}
      - EMBEDDING_MODEL=BAAI/bge-small-zh-v1.5
    depends_on:
      - qdrant
    volumes:
      - ./uploads:/app/uploads
      - ./models:/app/models

  qdrant:
    image: qdrant/qdrant:latest
    ports:
      - "6333:6333"
      - "6334:6334"
    volumes:
      - qdrant_data:/qdrant/storage

volumes:
  qdrant_data:
```

### Nginx配置（统一入口）

```nginx
# nginx.conf
upstream java_backend {
    server localhost:48080;
}

upstream python_ai {
    server localhost:8000;
}

server {
    listen 80;
    server_name localhost;

    # Java后端API
    location /admin-api/ {
        proxy_pass http://java_backend;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }

    # Python AI API
    location /ai-api/ {
        proxy_pass http://python_ai;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        
        # WebSocket支持（用于流式对话）
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
    }

    # 前端静态文件
    location / {
        root /var/www/html;
        try_files $uri $uri/ /index.html;
    }
}
```

---

## 📅 开发计划（详细版）

### Phase 0：环境准备 (0.5天)

| 任务 | 说明 | 验收标准 |
|------|------|----------|
| 确认运行环境 | Python 3.10+、Redis、MySQL、Qdrant | 版本检查通过 |
| 创建项目目录 | `bio-ai-service/` + Poetry/venv | 目录结构完整 |
| 配置环境变量 | `.env.sample` 模板 | 包含所有必要配置项 |
| 创建 Git 分支 | `ai-service` 分支 | 分支创建成功 |

**环境变量清单:**
```
OAUTH_REDIS_URL=redis://localhost:6379/0
JAVA_API_BASE=http://localhost:48080
QDRANT_HOST=localhost
QDRANT_PORT=6333
DEEPSEEK_API_KEY=your-key
QWEN_API_KEY=your-key
EMBEDDING_MODEL=BAAI/bge-small-zh-v1.5
```

### Phase 1：基础骨架与认证 (1天)

| 任务 | 说明 | 验收标准 |
|------|------|----------|
| FastAPI 入口 | `/ai-api/v1/health` 健康检查 | 返回 `{"code":0,"data":{"status":"healthy"}}` |
| Redis OAuth2 验证 | 读取 `oauth2_access_token:{token}` | 有效/无效/过期 Token 测试通过 |
| CommonResult 封装 | 统一响应格式 + 全局异常处理 | 所有接口返回 `{code,msg,data}` |
| 错误码对齐 | 与 Java 错误码体系一致 | 401/403/500 等正确返回 |
| 租户中间件 | Token/Header 提取 tenant_id | ContextVar 正确持有租户ID |
| 基础测试 | pytest 单元测试 | 认证、租户、响应格式测试通过 |

**交付物:**
- `app/main.py` - FastAPI 入口
- `app/core/auth.py` - OAuth2 Token 验证
- `app/core/tenant.py` - 租户上下文中间件
- `app/core/response.py` - CommonResult + 错误码
- `app/core/config.py` - 配置管理
- `tests/test_auth.py` - 认证测试
- `requirements.txt` - 依赖清单

### Phase 2：观测、限流与可靠性 (1天)

| 任务 | 说明 | 验收标准 |
|------|------|----------|
| JSON 日志 | 含 trace_id/tenant_id/user_id | 日志格式符合规范 |
| Prometheus 指标 | 请求计数/延迟/错误率 | `/metrics` 端点可访问 |
| 限流中间件 | 请求频率限制 | 超限返回 429 |
| httpx 重试/熔断 | 调用 Java/LLM 的可靠性 | 熔断触发测试通过 |
| SSE 基础管道 | 流式响应支持 | SSE 握手成功 |

**交付物:**
- `app/core/logging.py` - JSON 日志格式
- `app/core/middleware.py` - 限流 + 请求日志
- `app/core/http_client.py` - httpx 封装 + 重试/熔断
- `app/api/v1/stream.py` - SSE 测试端点

### Phase 3：知识库管线 (2天)

| 任务 | 说明 | 验收标准 |
|------|------|----------|
| 上传接口 | 大小/类型白名单 | 非法文件拒绝上传 |
| 异步队列 | Celery/RQ 后台处理 | 任务入队成功 |
| 文档解析 | Unstructured + 分割 | PDF/Word/Excel 解析成功 |
| 向量嵌入 | BGE-small-zh 嵌入 | 向量维度正确 |
| Qdrant 写入 | payload 含 tenant_id | 数据写入成功 |
| 知识库 CRUD | 列表按租户过滤 | 多租户隔离验证 |

**交付物:**
- `app/api/v1/knowledge.py` - 知识库 API
- `app/knowledge/loader.py` - 文档加载
- `app/knowledge/splitter.py` - 文本分割
- `app/knowledge/embedder.py` - 向量嵌入
- `app/tasks/document_task.py` - 异步任务
- `tests/test_knowledge.py` - 知识库测试

### Phase 4：RAG 对话 (1.5天)

| 任务 | 说明 | 验收标准 |
|------|------|----------|
| RAG Chain | 检索 + 生成链 | 基于知识库回答问题 |
| 租户过滤 | 检索时强制 tenant_id | 跨租户隔离验证 |
| 流式输出 | SSE 实时返回 | 前端可逐字渲染 |
| 模型分级 | DeepSeek → Qwen2 回退 | 主模型失败时自动切换 |
| 对话历史 | MySQL 存储 | 历史记录可查询 |

**交付物:**
- `app/api/v1/chat.py` - 对话 API
- `app/rag/chain.py` - RAG 链
- `app/rag/retriever.py` - 向量检索
- `app/services/chat_service.py` - 对话服务
- `app/models/chat.py` - 对话数据模型

### Phase 5：生物数据分析与报告 (1.5天)

| 任务 | 说明 | 验收标准 |
|------|------|----------|
| Java API 封装 | 带 Auth + tenant-id | 数据拉取成功 |
| 智能分析 | LLM 分析物种数据 | 生成专业洞察 |
| 报告生成 | Jinja2 + WeasyPrint | PDF 生成成功 |
| 审计留痕 | 记录生成者信息 | tenant_id/user_id 可追溯 |

**交付物:**
- `app/api/v1/analysis.py` - 分析 API
- `app/api/v1/report.py` - 报告 API
- `app/services/bio_data_service.py` - Java API 客户端
- `app/services/report_service.py` - 报告生成
- `templates/biodiversity_report.html` - 报告模板

### Phase 6：部署与联调 (1天)

| 任务 | 说明 | 验收标准 |
|------|------|----------|
| Dockerfile | 多阶段构建 | 镜像构建成功 |
| docker-compose | bio-ai + qdrant | 容器启动正常 |
| Nginx 配置 | /ai-api 路由 | 请求正确转发 |
| CORS 对齐 | 与 Java 一致 | 前端跨域正常 |
| 前后端联调 | 完整流程测试 | 所有功能可用 |

**交付物:**
- `Dockerfile`
- `docker-compose.yml`
- `nginx/ai-service.conf`
- `README.md` - 部署文档

---

### Phase 7：Text-to-SQL 数据对话 (4天) 🆕

| 任务 | 说明 | 验收标准 |
|------|------|----------|
| 数据源管理 | 连接MySQL/PostgreSQL | CRUD + 连接测试通过 |
| Schema提取 | 表结构/列信息/注释 | 完整提取Schema |
| SQL生成器 | LLM生成SQL | 自然语言→正确SQL |
| SQL校验器 | 安全校验(禁止DDL/DML) | 只允许SELECT |
| SQL执行器 | 只读执行+超时控制 | 安全执行返回结果 |
| 结果解释器 | AI解读查询结果 | 自然语言总结 |

**交付物:**
- `app/api/v1/data_chat.py` - 数据对话API
- `app/api/v1/datasource.py` - 数据源管理API
- `app/text2sql/schema_extractor.py` - Schema提取
- `app/text2sql/sql_generator.py` - SQL生成
- `app/text2sql/sql_validator.py` - SQL校验
- `app/text2sql/sql_executor.py` - SQL执行
- `app/text2sql/result_interpreter.py` - 结果解释
- `app/datasource/connection_manager.py` - 连接管理
- `tests/test_text2sql.py` - Text-to-SQL测试

### Phase 8：Agent 工作流编排 (5天) 🆕

| 任务 | 说明 | 验收标准 |
|------|------|----------|
| 工作流模型 | 节点/边/状态定义 | 模型定义完整 |
| 工作流引擎 | DAG执行+条件分支+并行 | 工作流正确执行 |
| 内置工具库 | 知识库/SQL/HTTP等工具 | 工具调用成功 |
| 预置模板 | 智能问答/数据分析/预警 | 模板可用 |
| 工作流API | CRUD + 执行 + 状态查询 | API可用 |
| 人工干预 | 暂停/确认/恢复 | 人工节点生效 |

**节点类型:**
- `START` - 开始节点
- `END` - 结束节点
- `LLM` - 大模型调用
- `TOOL` - 工具调用
- `CONDITION` - 条件判断
- `PARALLEL` - 并行分支
- `HUMAN` - 人工确认
- `CODE` - 代码执行

**内置工具:**
- `knowledge_search` - 知识库搜索
- `sql_query` - Text-to-SQL查询
- `analyze_data` - 数据分析
- `generate_report` - 报告生成
- `http_request` - HTTP请求
- `send_notification` - 发送通知

**预置工作流模板:**
1. **智能问答** - 知识库搜索 → 无结果 → SQL查询 → LLM回答
2. **数据分析报告** - 查询数据 → AI分析 → 生成报告 → 通知
3. **物种监测预警** - 获取数据 → 对比分析 → 判断 → 预警

**交付物:**
- `app/api/v1/workflow.py` - 工作流API
- `app/workflow/models.py` - 工作流模型
- `app/workflow/engine.py` - 执行引擎
- `app/workflow/tools.py` - 工具库
- `app/workflow/templates.py` - 预置模板
- `tests/test_workflow.py` - 工作流测试

---

### 验收测试清单

| 测试项 | 测试内容 | 预期结果 |
|--------|----------|----------|
| **认证** | 有效/无效/过期 Token | 正确返回 200/401 |
| **多租户** | A 租户数据被 B 租户检索 | 返回空结果 |
| **限流** | 超过频率限制 | 返回 429 |
| **熔断** | LLM/Java API 不可用 | 熔断生效，降级响应 |
| **流式** | SSE 对话 | 逐字返回 |
| **文件安全** | 上传 .exe 文件 | 拒绝上传 |
| **数据隔离** | AI 表写入/业务表只读 | 权限正确 |
| **Text-to-SQL** | 自然语言查询数据库 | 返回正确结果 |
| **SQL安全** | 尝试执行DELETE语句 | 拒绝执行 |
| **工作流执行** | 执行智能问答工作流 | 正确完成所有节点 |
| **条件分支** | 工作流条件判断 | 选择正确分支 |

---

**总计：约 16.5 天（不含前端页面开发）**

| Phase | 内容 | 时间 |
|-------|------|------|
| Phase 0 | 环境准备 | 0.5天 |
| Phase 1 | 基础骨架与认证 | 1天 |
| Phase 2 | 观测、限流与可靠性 | 1天 |
| Phase 3 | 知识库管线 | 2天 |
| Phase 4 | RAG对话 | 1.5天 |
| Phase 5 | 生物数据分析与报告 | 1.5天 |
| Phase 6 | 部署与联调 | 1天 |
| **Phase 7** | **Text-to-SQL 数据对话** | **4天** |
| **Phase 8** | **Agent 工作流编排** | **5天** |
| **总计** |  | **16.5天** |

> 注：前端页面开发（知识库管理、对话界面、数据对话、工作流设计器）约需额外 **11天**，可与后端并行开发。

---

## ✅ 方案优势

| 优势 | 说明 |
|------|------|
| **无需升级JDK** | Java后端保持JDK 8不变 |
| **Python AI生态** | 使用最成熟的LangChain/LlamaIndex |
| **独立部署** | AI服务可独立扩展、升级 |
| **认证复用** | 无需重新实现用户系统 |
| **租户隔离** | 向量库支持租户过滤 |
| **快速迭代** | Python开发效率高 |

---

## 🔗 依赖清单

```txt
# bio-ai-service/requirements.txt
# Web框架
fastapi==0.109.0
uvicorn[standard]==0.27.0
python-multipart==0.0.6

# LLM框架
langchain==0.1.0
langchain-community==0.0.10
llama-index==0.9.30
openai==1.7.0

# 向量数据库
qdrant-client==1.7.0

# 文档处理
unstructured[all-docs]==0.11.0

# 嵌入模型
sentence-transformers==2.2.2

# 认证
pyjwt==2.8.0

# 报告生成
jinja2==3.1.2
weasyprint==60.2

# HTTP客户端
httpx==0.26.0

# 工具
python-dotenv==1.0.0
pydantic==2.5.3
```

---

*文档创建时间: 2024-12-10*
*版本: v1.0*
