# DB-GPT 集成分析

## 一、当前 Bio AI Service 能力评估

### 1.1 已具备的能力

| 能力 | 当前状态 | 说明 |
|------|----------|------|
| **RAG对话** | ✅ 已实现 | 知识库问答、来源引用 |
| **知识库管理** | ✅ 已实现 | 文档上传、向量化、检索 |
| **多模型支持** | ✅ 已实现 | DeepSeek/Qwen降级策略 |
| **流式响应** | ✅ 已实现 | SSE实时输出 |
| **数据分析** | ✅ 部分实现 | 生物多样性指标计算 |

### 1.2 ❌ 尚未具备的能力

| 能力 | 说明 |
|------|------|
| **Text-to-SQL** | 自然语言直接查询数据库 |
| **数据源连接** | 连接MySQL/PostgreSQL等数据库 |
| **SQL生成与执行** | 生成SQL并安全执行 |
| **数据可视化** | 自动生成图表 |
| **Agent工作流** | 复杂任务自动拆解执行 |

---

## 二、DB-GPT 核心功能

### 2.1 功能概览

DB-GPT 是一个 **AI原生数据应用开发框架**，核心功能包括：

| 模块 | 功能 | 技术 |
|------|------|------|
| **Text2SQL** | 自然语言转SQL | LLM + Schema理解 + SQL生成 |
| **Multi-Data Source** | 多数据源连接 | MySQL/PostgreSQL/Excel/数仓 |
| **RAG** | 知识库问答 | 向量检索 + 重排序 |
| **SMMF** | 多模型管理 | LLaMA/Qwen/ChatGLM等 |
| **AWEL** | Agent工作流 | DAG编排、任务分解 |
| **GBI** | 生成式BI | 数据分析 + 报表生成 |

### 2.2 Text-to-SQL 工作流程

```
用户问题: "查询保护区内物种数量最多的前10个保护区"
    │
    ▼
┌─────────────────────────────────────────────────┐
│ 1. Schema理解                                    │
│    - 读取数据库表结构                            │
│    - 理解表关系和字段含义                        │
└─────────────────────────────────────────────────┘
    │
    ▼
┌─────────────────────────────────────────────────┐
│ 2. SQL生成                                       │
│    SELECT r.name, COUNT(s.id) as species_count  │
│    FROM reserve r                               │
│    JOIN species s ON s.reserve_id = r.id        │
│    GROUP BY r.id                                │
│    ORDER BY species_count DESC                  │
│    LIMIT 10                                     │
└─────────────────────────────────────────────────┘
    │
    ▼
┌─────────────────────────────────────────────────┐
│ 3. SQL校验与执行                                 │
│    - 语法检查                                    │
│    - 安全过滤（防注入）                          │
│    - 只读执行                                    │
└─────────────────────────────────────────────────┘
    │
    ▼
┌─────────────────────────────────────────────────┐
│ 4. 结果解释与可视化                              │
│    "根据查询结果，物种数量最多的保护区是..."    │
│    [自动生成柱状图]                              │
└─────────────────────────────────────────────────┘
```

---

## 三、集成方案分析

### 3.1 方案对比

| 方案 | 优点 | 缺点 | 工作量 |
|------|------|------|--------|
| **A. 直接使用DB-GPT** | 功能完整、开箱即用 | 需要独立部署、架构复杂 | 中 |
| **B. 集成DB-GPT核心模块** | 按需集成、灵活度高 | 需要深度了解源码 | 高 |
| **C. 自研Text-to-SQL** | 完全可控、轻量级 | 准确率需要优化 | 中 |
| **D. 混合方案** | 兼顾灵活和功能 | 需要维护多个组件 | 中高 |

### 3.2 推荐方案：C+D 混合方案

**理由**：
1. Bio AI Service已有成熟的RAG和多模型框架
2. 只需补充Text-to-SQL能力
3. 可以复用DB-GPT-Hub的提示词工程和微调思路
4. 保持架构一致性

---

## 四、自研 Text-to-SQL 实现方案

### 4.1 新增模块

```
bio-ai-service/
├── app/
│   ├── text2sql/                    # 新增模块
│   │   ├── __init__.py
│   │   ├── schema_extractor.py      # 数据库Schema提取
│   │   ├── sql_generator.py         # SQL生成器
│   │   ├── sql_validator.py         # SQL校验器
│   │   ├── sql_executor.py          # SQL执行器（只读）
│   │   └── result_interpreter.py    # 结果解释器
│   │
│   ├── datasource/                  # 新增模块
│   │   ├── __init__.py
│   │   ├── connection_manager.py    # 连接管理
│   │   ├── mysql_connector.py       # MySQL连接器
│   │   ├── postgresql_connector.py  # PostgreSQL连接器
│   │   └── models.py                # 数据源模型
│   │
│   └── api/v1/
│       ├── data_chat.py             # 数据对话API
│       └── datasource.py            # 数据源管理API
```

### 4.2 核心实现

#### Schema提取器

```python
# app/text2sql/schema_extractor.py
from typing import List, Dict
import sqlalchemy
from sqlalchemy import inspect

class SchemaExtractor:
    """提取数据库Schema信息"""
    
    def __init__(self, engine: sqlalchemy.Engine):
        self.engine = engine
        self.inspector = inspect(engine)
    
    def extract_schema(self) -> Dict:
        """提取完整Schema"""
        tables = {}
        for table_name in self.inspector.get_table_names():
            tables[table_name] = {
                "columns": self._get_columns(table_name),
                "primary_keys": self._get_primary_keys(table_name),
                "foreign_keys": self._get_foreign_keys(table_name),
                "comment": self._get_table_comment(table_name),
                "sample_data": self._get_sample_data(table_name)
            }
        return tables
    
    def _get_columns(self, table_name: str) -> List[Dict]:
        """获取列信息"""
        columns = []
        for col in self.inspector.get_columns(table_name):
            columns.append({
                "name": col["name"],
                "type": str(col["type"]),
                "nullable": col.get("nullable", True),
                "comment": col.get("comment", "")
            })
        return columns
    
    def to_prompt_format(self) -> str:
        """转换为Prompt格式"""
        schema = self.extract_schema()
        lines = ["### 数据库表结构\n"]
        
        for table, info in schema.items():
            lines.append(f"表名: {table}")
            if info.get("comment"):
                lines.append(f"说明: {info['comment']}")
            lines.append("字段:")
            for col in info["columns"]:
                lines.append(f"  - {col['name']} ({col['type']}): {col.get('comment', '')}")
            lines.append("")
        
        return "\n".join(lines)
```

#### SQL生成器

```python
# app/text2sql/sql_generator.py
from typing import Optional
from app.rag.llm import LLMManager

class SQLGenerator:
    """使用LLM生成SQL"""
    
    SYSTEM_PROMPT = """你是一个专业的SQL生成助手。根据用户的自然语言问题和数据库表结构，生成正确的SQL查询语句。

规则：
1. 只生成SELECT语句，禁止INSERT/UPDATE/DELETE
2. 使用标准SQL语法
3. 对于模糊查询使用LIKE
4. 合理使用JOIN连接相关表
5. 添加适当的LIMIT限制返回行数
6. 输出格式：只返回SQL语句，不要解释

{schema}
"""

    def __init__(self, llm_manager: LLMManager, schema_prompt: str):
        self.llm_manager = llm_manager
        self.schema_prompt = schema_prompt
    
    async def generate(self, question: str) -> str:
        """生成SQL"""
        system_prompt = self.SYSTEM_PROMPT.format(schema=self.schema_prompt)
        
        messages = [
            {"role": "system", "content": system_prompt},
            {"role": "user", "content": f"问题：{question}\n\n请生成SQL："}
        ]
        
        response = await self.llm_manager.generate(messages)
        sql = self._extract_sql(response)
        return sql
    
    def _extract_sql(self, response: str) -> str:
        """从响应中提取SQL"""
        # 移除markdown代码块
        sql = response.strip()
        if sql.startswith("```sql"):
            sql = sql[6:]
        if sql.startswith("```"):
            sql = sql[3:]
        if sql.endswith("```"):
            sql = sql[:-3]
        return sql.strip()
```

#### SQL校验器

```python
# app/text2sql/sql_validator.py
import sqlparse
from sqlparse.sql import Statement
from sqlparse.tokens import Keyword, DML

class SQLValidator:
    """SQL安全校验"""
    
    FORBIDDEN_KEYWORDS = [
        'INSERT', 'UPDATE', 'DELETE', 'DROP', 'TRUNCATE', 
        'ALTER', 'CREATE', 'GRANT', 'REVOKE', 'EXEC', 'EXECUTE'
    ]
    
    def validate(self, sql: str) -> tuple[bool, str]:
        """校验SQL安全性"""
        try:
            parsed = sqlparse.parse(sql)
            if not parsed:
                return False, "无效的SQL语句"
            
            stmt = parsed[0]
            
            # 检查是否为SELECT语句
            if not self._is_select(stmt):
                return False, "只允许SELECT查询"
            
            # 检查禁止的关键字
            sql_upper = sql.upper()
            for keyword in self.FORBIDDEN_KEYWORDS:
                if keyword in sql_upper:
                    return False, f"禁止使用关键字: {keyword}"
            
            # 检查注释和多语句
            if '--' in sql or '/*' in sql or ';' in sql[:-1]:
                return False, "禁止使用注释或多语句"
            
            return True, "校验通过"
            
        except Exception as e:
            return False, f"校验失败: {str(e)}"
    
    def _is_select(self, stmt: Statement) -> bool:
        """检查是否为SELECT语句"""
        for token in stmt.tokens:
            if token.ttype is DML:
                return token.value.upper() == 'SELECT'
        return False
```

#### SQL执行器

```python
# app/text2sql/sql_executor.py
from typing import List, Dict, Any
import sqlalchemy
from sqlalchemy import text

class SQLExecutor:
    """安全执行SQL（只读）"""
    
    MAX_ROWS = 1000
    TIMEOUT_SECONDS = 30
    
    def __init__(self, engine: sqlalchemy.Engine):
        self.engine = engine
    
    async def execute(self, sql: str) -> Dict[str, Any]:
        """执行SQL并返回结果"""
        # 添加LIMIT限制
        if 'LIMIT' not in sql.upper():
            sql = f"{sql.rstrip(';')} LIMIT {self.MAX_ROWS}"
        
        try:
            with self.engine.connect() as conn:
                # 设置只读事务
                conn.execute(text("SET TRANSACTION READ ONLY"))
                
                result = conn.execute(text(sql))
                columns = list(result.keys())
                rows = [dict(zip(columns, row)) for row in result.fetchall()]
                
                return {
                    "success": True,
                    "columns": columns,
                    "rows": rows,
                    "row_count": len(rows),
                    "sql": sql
                }
                
        except Exception as e:
            return {
                "success": False,
                "error": str(e),
                "sql": sql
            }
```

#### 结果解释器

```python
# app/text2sql/result_interpreter.py
from typing import Dict, Any
from app.rag.llm import LLMManager

class ResultInterpreter:
    """解释SQL结果"""
    
    SYSTEM_PROMPT = """你是一个数据分析助手。根据用户的问题和SQL查询结果，用自然语言解释数据含义。

要求：
1. 简洁明了地总结主要发现
2. 突出关键数据点
3. 如果数据量大，只总结关键信息
4. 可以给出分析建议
"""
    
    def __init__(self, llm_manager: LLMManager):
        self.llm_manager = llm_manager
    
    async def interpret(
        self, 
        question: str, 
        sql: str, 
        result: Dict[str, Any]
    ) -> str:
        """解释查询结果"""
        if not result["success"]:
            return f"查询执行失败: {result.get('error', '未知错误')}"
        
        # 构建上下文
        rows = result["rows"]
        if len(rows) > 20:
            data_summary = f"共{len(rows)}条记录，前10条:\n{rows[:10]}"
        else:
            data_summary = str(rows)
        
        messages = [
            {"role": "system", "content": self.SYSTEM_PROMPT},
            {"role": "user", "content": f"""
用户问题: {question}

执行的SQL: {sql}

查询结果: {data_summary}

请解释这个查询结果：
"""}
        ]
        
        response = await self.llm_manager.generate(messages)
        return response
```

### 4.3 数据对话API

```python
# app/api/v1/data_chat.py
from fastapi import APIRouter, Depends
from pydantic import BaseModel
from typing import Optional, List

router = APIRouter(prefix="/data-chat", tags=["数据对话"])

class DataChatRequest(BaseModel):
    question: str
    datasourceId: str
    stream: bool = False
    showSql: bool = True

class DataChatResponse(BaseModel):
    sql: str
    result: dict
    interpretation: str
    chartRecommendation: Optional[str] = None

@router.post("/query")
async def data_chat(request: DataChatRequest):
    """
    自然语言查询数据库
    
    示例:
    - "查询物种数量最多的10个保护区"
    - "最近一年新增了多少濒危物种"
    - "各保护级别的物种分布情况"
    """
    # 1. 获取数据源连接
    datasource = await get_datasource(request.datasourceId)
    
    # 2. 提取Schema
    schema_extractor = SchemaExtractor(datasource.engine)
    schema_prompt = schema_extractor.to_prompt_format()
    
    # 3. 生成SQL
    sql_generator = SQLGenerator(llm_manager, schema_prompt)
    sql = await sql_generator.generate(request.question)
    
    # 4. 校验SQL
    validator = SQLValidator()
    is_valid, message = validator.validate(sql)
    if not is_valid:
        raise HTTPException(400, f"SQL校验失败: {message}")
    
    # 5. 执行SQL
    executor = SQLExecutor(datasource.engine)
    result = await executor.execute(sql)
    
    # 6. 解释结果
    interpreter = ResultInterpreter(llm_manager)
    interpretation = await interpreter.interpret(
        request.question, sql, result
    )
    
    return {
        "code": 0,
        "data": {
            "sql": sql if request.showSql else None,
            "result": result,
            "interpretation": interpretation
        }
    }
```

### 4.4 数据源管理API

```python
# app/api/v1/datasource.py
from fastapi import APIRouter
from pydantic import BaseModel
from typing import Literal

router = APIRouter(prefix="/datasources", tags=["数据源"])

class DatasourceCreate(BaseModel):
    name: str
    type: Literal["mysql", "postgresql", "sqlite"]
    host: str
    port: int
    database: str
    username: str
    password: str
    description: Optional[str] = None

@router.post("")
async def create_datasource(request: DatasourceCreate):
    """创建数据源"""
    # 测试连接
    # 加密存储密码
    # 保存到数据库
    pass

@router.get("")
async def list_datasources():
    """列出数据源"""
    pass

@router.get("/{id}/schema")
async def get_schema(id: str):
    """获取数据源Schema"""
    pass

@router.post("/{id}/test")
async def test_connection(id: str):
    """测试连接"""
    pass
```

---

## 五、前端更新

### 5.1 新增菜单

```
🤖 生物AI (BioAI)
├── 💬 智能对话
├── 📚 知识库管理
├── 🗄️ 数据对话 ⭐新增
│   ├── 数据源管理        # 配置数据库连接
│   └── 数据问答          # 自然语言查询
├── 📊 数据分析
├── 📋 分析报告
└── ⚙️ 模型配置
```

### 5.2 数据问答界面

```
┌─────────────────────────────────────────────────────────────────┐
│ 🗄️ 数据对话                                                    │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│ 数据源: [生物多样性数据库 ▼]              [管理数据源]          │
│                                                                 │
│ ┌─────────────────────────────────────────────────────────────┐ │
│ │ 查询保护区内物种数量最多的前10个保护区                      │ │
│ └─────────────────────────────────────────────────────────────┘ │
│                                          ☑ 显示SQL  [查询]      │
├─────────────────────────────────────────────────────────────────┤
│ 生成的SQL:                                                      │
│ ┌─────────────────────────────────────────────────────────────┐ │
│ │ SELECT r.name, COUNT(s.id) as species_count                 │ │
│ │ FROM reserve r                                              │ │
│ │ JOIN species s ON s.reserve_id = r.id                       │ │
│ │ GROUP BY r.id                                               │ │
│ │ ORDER BY species_count DESC LIMIT 10                        │ │
│ └─────────────────────────────────────────────────────────────┘ │
│                                                                 │
│ 查询结果:                                                       │
│ ┌─────────────────────────────────────────────────────────────┐ │
│ │ 保护区名称          │ 物种数量                              │ │
│ │─────────────────────│───────────────────────────────────────│ │
│ │ 四川卧龙            │ 156                                   │ │
│ │ 陕西秦岭            │ 142                                   │ │
│ │ 甘肃白水江          │ 128                                   │ │
│ │ ...                 │ ...                                   │ │
│ └─────────────────────────────────────────────────────────────┘ │
│                                                                 │
│ AI解读:                                                         │
│ ┌─────────────────────────────────────────────────────────────┐ │
│ │ 根据查询结果，物种数量最多的保护区是四川卧龙，共有156种物种。│ │
│ │ 前三名的保护区都位于大熊猫栖息地核心区域，说明这些地区的     │ │
│ │ 生物多样性保护工作取得了显著成效。                           │ │
│ │                                                             │ │
│ │ 建议：可进一步分析这些保护区的保护级别分布情况。             │ │
│ └─────────────────────────────────────────────────────────────┘ │
│                                                                 │
│                     [复制SQL] [导出数据] [生成图表]             │
└─────────────────────────────────────────────────────────────────┘
```

---

## 六、开发时间评估

| 阶段 | 内容 | 时间 |
|------|------|------|
| 1 | 数据源管理模块 | 1天 |
| 2 | Schema提取器 | 0.5天 |
| 3 | SQL生成器 | 1天 |
| 4 | SQL校验与执行 | 1天 |
| 5 | 结果解释器 | 0.5天 |
| 6 | API集成与测试 | 1天 |
| 7 | 前端页面 | 2天 |
| **总计** |  | **7天** |

---

## 七、DB-GPT可复用的资源

虽然不直接集成DB-GPT，但可以参考/复用以下资源：

### 7.1 DB-GPT-Hub 提示词模板

- Spider数据集的Prompt模板
- Few-shot示例格式
- Schema表示方法

### 7.2 SQL生成优化技巧

- 表关系理解
- 列名匹配
- 复杂查询分解

### 7.3 评估方法

- 执行准确率评估
- SQL语法检查
- 结果一致性验证

---

## 八、总结

| 维度 | 当前状态 | 集成后 |
|------|----------|--------|
| 知识库问答 | ✅ 已实现 | ✅ 保持 |
| 文档对话 | ✅ 已实现 | ✅ 保持 |
| **数据库对话** | ❌ 未实现 | ✅ 新增 |
| Text-to-SQL | ❌ 未实现 | ✅ 新增 |
| 多数据源 | ❌ 未实现 | ✅ 新增 |
| 结果可视化 | ❌ 未实现 | ✅ 新增 |

**推荐方案**: 自研Text-to-SQL模块 + 轻量级Agent工作流，保持架构一致性。

---

## 九、Agent 工作流编排设计

### 9.1 复杂度评估

| 功能 | 复杂度 | 说明 |
|------|--------|------|
| **基础DAG执行** | ⭐⭐ 低 | 有向无环图节点执行 |
| **条件分支** | ⭐⭐ 低 | 根据条件选择路径 |
| **循环/重试** | ⭐⭐⭐ 中 | 支持循环和错误重试 |
| **并行执行** | ⭐⭐⭐ 中 | 多节点并行处理 |
| **人工干预** | ⭐⭐⭐⭐ 中高 | 暂停等待人工确认 |
| **持久化状态** | ⭐⭐⭐⭐ 中高 | 长时间任务状态保存 |

**结论**: 实现基础到中等复杂度的功能（DAG执行、条件分支、并行、重试），约需 **5-6天**，完全可控。

### 9.2 架构设计

```
┌─────────────────────────────────────────────────────────────────┐
│                      Agent Workflow Engine                       │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  ┌─────────────┐    ┌─────────────┐    ┌─────────────┐         │
│  │   Workflow  │    │    Node     │    │    Edge     │         │
│  │  Definition │───▶│  Executor   │───▶│   Router    │         │
│  └─────────────┘    └─────────────┘    └─────────────┘         │
│         │                  │                  │                 │
│         ▼                  ▼                  ▼                 │
│  ┌─────────────┐    ┌─────────────┐    ┌─────────────┐         │
│  │    State    │◀──▶│   Tools     │    │  Condition  │         │
│  │   Manager   │    │   Library   │    │  Evaluator  │         │
│  └─────────────┘    └─────────────┘    └─────────────┘         │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

### 9.3 核心模型

```python
# app/workflow/models.py
from typing import List, Dict, Any, Optional, Literal
from pydantic import BaseModel
from enum import Enum

class NodeType(str, Enum):
    START = "start"           # 开始节点
    END = "end"               # 结束节点
    LLM = "llm"               # LLM调用
    TOOL = "tool"             # 工具调用
    CONDITION = "condition"   # 条件判断
    PARALLEL = "parallel"     # 并行分支
    HUMAN = "human"           # 人工确认
    CODE = "code"             # 代码执行

class NodeStatus(str, Enum):
    PENDING = "pending"
    RUNNING = "running"
    COMPLETED = "completed"
    FAILED = "failed"
    WAITING = "waiting"       # 等待人工确认

class WorkflowNode(BaseModel):
    """工作流节点"""
    id: str
    name: str
    type: NodeType
    config: Dict[str, Any] = {}
    # LLM节点配置
    prompt_template: Optional[str] = None
    model_id: Optional[str] = None
    # 工具节点配置
    tool_name: Optional[str] = None
    tool_params: Optional[Dict] = None
    # 条件节点配置
    condition: Optional[str] = None  # Python表达式

class WorkflowEdge(BaseModel):
    """工作流边"""
    source: str
    target: str
    condition: Optional[str] = None  # 条件表达式

class WorkflowDefinition(BaseModel):
    """工作流定义"""
    id: str
    name: str
    description: str
    nodes: List[WorkflowNode]
    edges: List[WorkflowEdge]
    variables: Dict[str, Any] = {}  # 全局变量

class WorkflowState(BaseModel):
    """工作流执行状态"""
    workflow_id: str
    execution_id: str
    current_node: str
    status: NodeStatus
    variables: Dict[str, Any]       # 运行时变量
    history: List[Dict[str, Any]]   # 执行历史
    error: Optional[str] = None
```

### 9.4 内置工具库

```python
# app/workflow/tools.py
from typing import Callable, Dict, Any

class ToolRegistry:
    """工具注册表"""
    
    def __init__(self):
        self._tools: Dict[str, Callable] = {}
        self._register_builtin_tools()
    
    def _register_builtin_tools(self):
        """注册内置工具"""
        # 知识库搜索
        self.register("knowledge_search", self._knowledge_search)
        # 数据库查询
        self.register("sql_query", self._sql_query)
        # 数据分析
        self.register("analyze_data", self._analyze_data)
        # 生成报告
        self.register("generate_report", self._generate_report)
        # HTTP请求
        self.register("http_request", self._http_request)
        # 发送通知
        self.register("send_notification", self._send_notification)
    
    def register(self, name: str, func: Callable):
        self._tools[name] = func
    
    async def execute(self, name: str, params: Dict) -> Any:
        if name not in self._tools:
            raise ValueError(f"Tool not found: {name}")
        return await self._tools[name](params)
    
    # === 内置工具实现 ===
    
    async def _knowledge_search(self, params: Dict) -> Dict:
        """搜索知识库"""
        kb_id = params["knowledge_base_id"]
        query = params["query"]
        top_k = params.get("top_k", 5)
        # 调用知识库服务
        results = await knowledge_service.search(kb_id, query, top_k)
        return {"results": results}
    
    async def _sql_query(self, params: Dict) -> Dict:
        """执行SQL查询"""
        datasource_id = params["datasource_id"]
        question = params["question"]
        # 调用Text-to-SQL服务
        result = await text2sql_service.query(datasource_id, question)
        return result
    
    async def _analyze_data(self, params: Dict) -> Dict:
        """分析数据"""
        data = params["data"]
        analysis_type = params.get("type", "summary")
        # 调用分析服务
        return await analysis_service.analyze(data, analysis_type)
    
    async def _generate_report(self, params: Dict) -> Dict:
        """生成报告"""
        title = params["title"]
        content = params["content"]
        template = params.get("template", "default")
        # 调用报告服务
        report = await report_service.generate(title, content, template)
        return {"report_id": report.id, "url": report.url}
    
    async def _http_request(self, params: Dict) -> Dict:
        """发送HTTP请求"""
        import httpx
        async with httpx.AsyncClient() as client:
            response = await client.request(
                method=params.get("method", "GET"),
                url=params["url"],
                headers=params.get("headers", {}),
                json=params.get("body")
            )
            return {"status": response.status_code, "data": response.json()}
    
    async def _send_notification(self, params: Dict) -> Dict:
        """发送通知"""
        # 可扩展：邮件、钉钉、微信等
        channel = params.get("channel", "log")
        message = params["message"]
        # 实现通知逻辑
        return {"sent": True}
```

### 9.5 工作流引擎

```python
# app/workflow/engine.py
import asyncio
from typing import Dict, Any, Optional
from app.workflow.models import *
from app.workflow.tools import ToolRegistry
from app.rag.llm import LLMManager

class WorkflowEngine:
    """工作流执行引擎"""
    
    def __init__(self, llm_manager: LLMManager):
        self.llm_manager = llm_manager
        self.tools = ToolRegistry()
        self._running_workflows: Dict[str, WorkflowState] = {}
    
    async def execute(
        self, 
        workflow: WorkflowDefinition, 
        inputs: Dict[str, Any]
    ) -> Dict[str, Any]:
        """执行工作流"""
        import uuid
        
        # 初始化状态
        state = WorkflowState(
            workflow_id=workflow.id,
            execution_id=str(uuid.uuid4()),
            current_node="start",
            status=NodeStatus.RUNNING,
            variables={**workflow.variables, **inputs, "_input": inputs},
            history=[]
        )
        
        self._running_workflows[state.execution_id] = state
        
        try:
            # 找到开始节点
            start_node = self._find_node(workflow, "start")
            if not start_node:
                raise ValueError("Workflow must have a start node")
            
            # 执行工作流
            result = await self._execute_from_node(workflow, state, start_node)
            state.status = NodeStatus.COMPLETED
            
            return {
                "execution_id": state.execution_id,
                "status": "completed",
                "result": result,
                "history": state.history
            }
            
        except Exception as e:
            state.status = NodeStatus.FAILED
            state.error = str(e)
            return {
                "execution_id": state.execution_id,
                "status": "failed",
                "error": str(e),
                "history": state.history
            }
        finally:
            del self._running_workflows[state.execution_id]
    
    async def _execute_from_node(
        self, 
        workflow: WorkflowDefinition,
        state: WorkflowState, 
        node: WorkflowNode
    ) -> Any:
        """从指定节点开始执行"""
        state.current_node = node.id
        
        # 记录历史
        state.history.append({
            "node_id": node.id,
            "node_name": node.name,
            "type": node.type,
            "timestamp": datetime.now().isoformat()
        })
        
        # 根据节点类型执行
        result = await self._execute_node(node, state)
        
        # 更新变量
        if result is not None:
            state.variables[f"_{node.id}_output"] = result
        
        # 查找下一个节点
        next_nodes = self._find_next_nodes(workflow, node, state)
        
        if not next_nodes:
            return result
        
        # 并行节点
        if len(next_nodes) > 1 and node.type == NodeType.PARALLEL:
            tasks = [
                self._execute_from_node(workflow, state, n) 
                for n in next_nodes
            ]
            results = await asyncio.gather(*tasks)
            return results
        
        # 单一后续节点
        return await self._execute_from_node(workflow, state, next_nodes[0])
    
    async def _execute_node(
        self, 
        node: WorkflowNode, 
        state: WorkflowState
    ) -> Any:
        """执行单个节点"""
        
        if node.type == NodeType.START:
            return state.variables.get("_input")
        
        elif node.type == NodeType.END:
            return state.variables.get("_result")
        
        elif node.type == NodeType.LLM:
            return await self._execute_llm_node(node, state)
        
        elif node.type == NodeType.TOOL:
            return await self._execute_tool_node(node, state)
        
        elif node.type == NodeType.CONDITION:
            return await self._execute_condition_node(node, state)
        
        elif node.type == NodeType.CODE:
            return await self._execute_code_node(node, state)
        
        elif node.type == NodeType.HUMAN:
            return await self._execute_human_node(node, state)
        
        else:
            raise ValueError(f"Unknown node type: {node.type}")
    
    async def _execute_llm_node(
        self, 
        node: WorkflowNode, 
        state: WorkflowState
    ) -> str:
        """执行LLM节点"""
        # 渲染提示词模板
        prompt = self._render_template(node.prompt_template, state.variables)
        
        messages = [{"role": "user", "content": prompt}]
        
        if node.config.get("system_prompt"):
            messages.insert(0, {
                "role": "system", 
                "content": node.config["system_prompt"]
            })
        
        response = await self.llm_manager.generate(
            messages, 
            model_id=node.model_id
        )
        
        return response
    
    async def _execute_tool_node(
        self, 
        node: WorkflowNode, 
        state: WorkflowState
    ) -> Any:
        """执行工具节点"""
        # 渲染参数
        params = {}
        for key, value in (node.tool_params or {}).items():
            if isinstance(value, str) and value.startswith("{{"):
                params[key] = self._render_template(value, state.variables)
            else:
                params[key] = value
        
        result = await self.tools.execute(node.tool_name, params)
        return result
    
    async def _execute_condition_node(
        self, 
        node: WorkflowNode, 
        state: WorkflowState
    ) -> bool:
        """执行条件节点"""
        # 安全执行条件表达式
        condition = node.condition
        result = eval(condition, {"__builtins__": {}}, state.variables)
        return bool(result)
    
    async def _execute_code_node(
        self, 
        node: WorkflowNode, 
        state: WorkflowState
    ) -> Any:
        """执行代码节点（沙箱环境）"""
        code = node.config.get("code", "")
        # 使用受限的执行环境
        safe_globals = {
            "__builtins__": {
                "len": len, "str": str, "int": int, "float": float,
                "list": list, "dict": dict, "sum": sum, "max": max, "min": min
            }
        }
        local_vars = dict(state.variables)
        exec(code, safe_globals, local_vars)
        return local_vars.get("result")
    
    async def _execute_human_node(
        self, 
        node: WorkflowNode, 
        state: WorkflowState
    ) -> Any:
        """执行人工确认节点"""
        state.status = NodeStatus.WAITING
        # 发送通知等待人工确认
        # 实际实现需要持久化状态并等待回调
        # 这里简化为自动通过
        return {"approved": True}
    
    def _render_template(self, template: str, variables: Dict) -> str:
        """渲染模板变量"""
        import re
        def replace(match):
            key = match.group(1).strip()
            return str(variables.get(key, match.group(0)))
        return re.sub(r'\{\{(.+?)\}\}', replace, template)
    
    def _find_node(self, workflow: WorkflowDefinition, node_id: str) -> Optional[WorkflowNode]:
        """查找节点"""
        for node in workflow.nodes:
            if node.id == node_id or node.type.value == node_id:
                return node
        return None
    
    def _find_next_nodes(
        self, 
        workflow: WorkflowDefinition, 
        current: WorkflowNode,
        state: WorkflowState
    ) -> List[WorkflowNode]:
        """查找下一个节点"""
        next_nodes = []
        for edge in workflow.edges:
            if edge.source == current.id:
                # 检查条件
                if edge.condition:
                    if not eval(edge.condition, {"__builtins__": {}}, state.variables):
                        continue
                target = self._find_node(workflow, edge.target)
                if target:
                    next_nodes.append(target)
        return next_nodes
```

### 9.6 预置工作流模板

```python
# app/workflow/templates.py

# 模板1：智能问答工作流
SMART_QA_WORKFLOW = {
    "id": "smart_qa",
    "name": "智能问答",
    "description": "先搜索知识库，如果没有结果则查询数据库",
    "nodes": [
        {"id": "start", "name": "开始", "type": "start"},
        {"id": "kb_search", "name": "知识库搜索", "type": "tool",
         "tool_name": "knowledge_search",
         "tool_params": {"knowledge_base_id": "{{kb_id}}", "query": "{{question}}"}},
        {"id": "check_results", "name": "检查结果", "type": "condition",
         "condition": "len(_kb_search_output.get('results', [])) > 0"},
        {"id": "kb_answer", "name": "基于知识库回答", "type": "llm",
         "prompt_template": "根据以下资料回答问题：\n资料：{{_kb_search_output}}\n问题：{{question}}"},
        {"id": "sql_query", "name": "查询数据库", "type": "tool",
         "tool_name": "sql_query",
         "tool_params": {"datasource_id": "{{ds_id}}", "question": "{{question}}"}},
        {"id": "sql_answer", "name": "基于数据回答", "type": "llm",
         "prompt_template": "根据查询结果回答问题：\n结果：{{_sql_query_output}}\n问题：{{question}}"},
        {"id": "end", "name": "结束", "type": "end"}
    ],
    "edges": [
        {"source": "start", "target": "kb_search"},
        {"source": "kb_search", "target": "check_results"},
        {"source": "check_results", "target": "kb_answer", "condition": "_check_results_output == True"},
        {"source": "check_results", "target": "sql_query", "condition": "_check_results_output == False"},
        {"source": "kb_answer", "target": "end"},
        {"source": "sql_query", "target": "sql_answer"},
        {"source": "sql_answer", "target": "end"}
    ]
}

# 模板2：数据分析报告工作流
DATA_ANALYSIS_WORKFLOW = {
    "id": "data_analysis",
    "name": "数据分析报告",
    "description": "查询数据、分析、生成报告",
    "nodes": [
        {"id": "start", "name": "开始", "type": "start"},
        {"id": "query_data", "name": "查询数据", "type": "tool",
         "tool_name": "sql_query",
         "tool_params": {"datasource_id": "{{ds_id}}", "question": "{{query}}"}},
        {"id": "analyze", "name": "AI分析", "type": "llm",
         "prompt_template": "分析以下数据并给出洞察：\n{{_query_data_output}}"},
        {"id": "generate_report", "name": "生成报告", "type": "tool",
         "tool_name": "generate_report",
         "tool_params": {"title": "{{title}}", "content": "{{_analyze_output}}"}},
        {"id": "notify", "name": "发送通知", "type": "tool",
         "tool_name": "send_notification",
         "tool_params": {"message": "报告已生成：{{_generate_report_output.url}}"}},
        {"id": "end", "name": "结束", "type": "end"}
    ],
    "edges": [
        {"source": "start", "target": "query_data"},
        {"source": "query_data", "target": "analyze"},
        {"source": "analyze", "target": "generate_report"},
        {"source": "generate_report", "target": "notify"},
        {"source": "notify", "target": "end"}
    ]
}

# 模板3：物种监测预警工作流
SPECIES_ALERT_WORKFLOW = {
    "id": "species_alert",
    "name": "物种监测预警",
    "description": "监测物种数据变化，触发预警",
    "nodes": [
        {"id": "start", "name": "开始", "type": "start"},
        {"id": "fetch_current", "name": "获取当前数据", "type": "tool",
         "tool_name": "sql_query",
         "tool_params": {"datasource_id": "{{ds_id}}", "question": "查询最近30天物种观测数据"}},
        {"id": "fetch_baseline", "name": "获取基线数据", "type": "tool",
         "tool_name": "sql_query",
         "tool_params": {"datasource_id": "{{ds_id}}", "question": "查询去年同期物种观测数据"}},
        {"id": "compare", "name": "对比分析", "type": "llm",
         "prompt_template": "对比分析物种数据变化：\n当前：{{_fetch_current_output}}\n基线：{{_fetch_baseline_output}}\n输出变化百分比"},
        {"id": "check_alert", "name": "检查是否预警", "type": "condition",
         "condition": "'下降' in _compare_output or '减少' in _compare_output"},
        {"id": "send_alert", "name": "发送预警", "type": "tool",
         "tool_name": "send_notification",
         "tool_params": {"channel": "alert", "message": "物种预警：{{_compare_output}}"}},
        {"id": "end", "name": "结束", "type": "end"}
    ],
    "edges": [
        {"source": "start", "target": "fetch_current"},
        {"source": "fetch_current", "target": "fetch_baseline"},
        {"source": "fetch_baseline", "target": "compare"},
        {"source": "compare", "target": "check_alert"},
        {"source": "check_alert", "target": "send_alert", "condition": "_check_alert_output == True"},
        {"source": "check_alert", "target": "end", "condition": "_check_alert_output == False"},
        {"source": "send_alert", "target": "end"}
    ]
}
```

### 9.7 工作流API

```python
# app/api/v1/workflow.py
from fastapi import APIRouter, Depends
from app.workflow.engine import WorkflowEngine
from app.workflow.models import WorkflowDefinition

router = APIRouter(prefix="/workflows", tags=["工作流"])

@router.get("")
async def list_workflows():
    """列出所有工作流"""
    pass

@router.post("")
async def create_workflow(workflow: WorkflowDefinition):
    """创建工作流"""
    pass

@router.get("/{id}")
async def get_workflow(id: str):
    """获取工作流详情"""
    pass

@router.post("/{id}/execute")
async def execute_workflow(id: str, inputs: dict):
    """执行工作流"""
    workflow = await get_workflow_by_id(id)
    engine = WorkflowEngine(llm_manager)
    result = await engine.execute(workflow, inputs)
    return {"code": 0, "data": result}

@router.get("/executions/{execution_id}")
async def get_execution(execution_id: str):
    """获取执行状态"""
    pass

@router.get("/templates")
async def list_templates():
    """列出预置模板"""
    return {
        "code": 0,
        "data": [
            {"id": "smart_qa", "name": "智能问答", "description": "知识库+数据库混合问答"},
            {"id": "data_analysis", "name": "数据分析报告", "description": "查询-分析-报告"},
            {"id": "species_alert", "name": "物种监测预警", "description": "数据监测与预警"}
        ]
    }
```

### 9.8 前端工作流设计器

```
┌─────────────────────────────────────────────────────────────────┐
│ 🔄 工作流编排                               [保存] [运行] [清空] │
├─────────────────────────────────────────────────────────────────┤
│ 工具箱           │ 画布                                        │
│                 │                                              │
│ ┌─────────────┐ │    ┌───────┐                                │
│ │ 📥 开始     │ │    │ START │                                │
│ └─────────────┘ │    └───┬───┘                                │
│ ┌─────────────┐ │        │                                    │
│ │ 🤖 LLM调用  │ │        ▼                                    │
│ └─────────────┘ │    ┌───────────┐                            │
│ ┌─────────────┐ │    │ 知识库搜索 │                            │
│ │ 🔧 工具调用  │ │    └─────┬─────┘                            │
│ └─────────────┘ │          │                                  │
│ ┌─────────────┐ │          ▼                                  │
│ │ ❓ 条件判断  │ │    ┌───────────┐                            │
│ └─────────────┘ │    │ 检查结果   │───────┐                    │
│ ┌─────────────┐ │    └─────┬─────┘       │                    │
│ │ ⚡ 并行执行  │ │     有结果│        无结果│                    │
│ └─────────────┘ │          ▼              ▼                    │
│ ┌─────────────┐ │    ┌─────────┐    ┌─────────┐              │
│ │ 👤 人工确认  │ │    │ LLM回答 │    │ SQL查询 │              │
│ └─────────────┘ │    └────┬────┘    └────┬────┘              │
│ ┌─────────────┐ │         │              │                    │
│ │ 📤 结束     │ │         └──────┬───────┘                    │
│ └─────────────┘ │                ▼                            │
│                 │           ┌───────┐                         │
│ [从模板创建]    │           │  END  │                         │
│                 │           └───────┘                         │
├─────────────────┴──────────────────────────────────────────────┤
│ 节点配置                                                       │
│ ┌─────────────────────────────────────────────────────────────┐ │
│ │ 节点名称: [知识库搜索]                                      │ │
│ │ 工具: [knowledge_search ▼]                                  │ │
│ │ 参数:                                                       │ │
│ │   knowledge_base_id: [{{kb_id}}]                           │ │
│ │   query: [{{question}}]                                     │ │
│ └─────────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────────┘
```

---

## 十、更新后的开发时间评估

| 阶段 | 内容 | 时间 |
|------|------|------|
| **Text-to-SQL** | 数据源+SQL生成+执行+解释 | 4天 |
| **Agent工作流** | 引擎+工具库+模板+API | 5天 |
| **前端-数据对话** | 数据源管理+数据问答 | 2天 |
| **前端-工作流** | 设计器+执行监控 | 3天 |
| **测试与优化** | 集成测试+性能优化 | 2天 |
| **总计** |  | **16天** |

---

## 十一、功能全景图

```
┌─────────────────────────────────────────────────────────────────┐
│                     Bio AI Service 功能全景                      │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐             │
│  │   RAG对话   │  │ Text-to-SQL │  │ Agent工作流 │             │
│  │  (已实现)   │  │  (待实现)   │  │  (待实现)   │             │
│  └──────┬──────┘  └──────┬──────┘  └──────┬──────┘             │
│         │                │                │                     │
│         └────────────────┼────────────────┘                     │
│                          │                                      │
│                          ▼                                      │
│              ┌───────────────────────┐                          │
│              │     LLM Manager       │                          │
│              │  DeepSeek/Qwen/Mock   │                          │
│              └───────────────────────┘                          │
│                          │                                      │
│         ┌────────────────┼────────────────┐                     │
│         │                │                │                     │
│         ▼                ▼                ▼                     │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐             │
│  │  向量数据库  │  │   MySQL等   │  │  工具注册表  │             │
│  │   Qdrant    │  │   数据源    │  │   内置工具   │             │
│  └─────────────┘  └─────────────┘  └─────────────┘             │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```
