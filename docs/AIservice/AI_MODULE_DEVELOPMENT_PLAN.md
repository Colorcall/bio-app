# 生物多样性系统 AI 模块开发计划

## 📋 项目概述

为生物多样性系统开发一个企业级AI模块，集成大语言模型能力，实现数据分析、知识库问答、报告生成等智能服务功能。

---

## 🎯 核心功能需求

| 功能模块 | 描述 | 优先级 |
|---------|------|--------|
| **AI对话** | 基于生物多样性数据的智能问答 | P0 |
| **知识库** | 文档/图片/视频资料的向量化存储与检索 | P0 |
| **数据分析** | 物种数据智能分析、趋势预测 | P1 |
| **报告生成** | 自动生成生物多样性调查报告 | P1 |
| **图像识别** | 物种图片智能识别与分类 | P2 |
| **工作流** | AI辅助的数据审核与处理流程 | P2 |

---

## 🏗️ 技术架构设计

### 1. 技术选型对比

| 方案 | 框架 | JDK要求 | 优势 | 劣势 |
|------|------|---------|------|------|
| **方案A** | Spring AI (现有yudao-module-ai) | JDK 17+ | 功能完整、与项目集成度高 | 需升级JDK |
| **方案B** | LangChain4J | JDK 8+ | 兼容当前JDK 8环境 | 需自行集成 |
| **方案C** | 自定义HTTP调用 | JDK 8+ | 完全可控、轻量 | 开发工作量大 |

### 2. 推荐方案：方案A (升级到JDK 17 + Spring AI)

**理由**：
1. 项目已有完整的 `yudao-module-ai` 模块，包含对话、知识库、图像等功能
2. 框架支持多种LLM平台（DeepSeek、通义千问、OpenAI等）
3. 减少开发周期，聚焦业务定制

### 3. 系统架构图

```
┌─────────────────────────────────────────────────────────────┐
│                      前端 (Vue3 + Element Plus)              │
├─────────────────────────────────────────────────────────────┤
│  AI对话界面 │ 知识库管理 │ 报告生成 │ 图像识别 │ 数据分析    │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                    yudao-module-bioai                        │
├─────────────────────────────────────────────────────────────┤
│  BioAiChatService    │ 生物专业对话服务                      │
│  BioKnowledgeService │ 生物知识库服务                        │
│  BioReportService    │ 报告生成服务                          │
│  BioImageAiService   │ 物种图像识别服务                      │
│  BioDataAnalysis     │ 数据智能分析服务                      │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                    yudao-module-ai (底层)                    │
├─────────────────────────────────────────────────────────────┤
│  Spring AI Framework │ LLM客户端 │ 向量数据库 │ Embedding    │
└─────────────────────────────────────────────────────────────┘
                              │
            ┌─────────────────┼─────────────────┐
            ▼                 ▼                 ▼
    ┌───────────────┐ ┌───────────────┐ ┌───────────────┐
    │   LLM服务      │ │  向量数据库    │ │  业务数据库    │
    │  (DeepSeek/   │ │  (Milvus/    │ │  (MySQL)      │
    │   OpenAI等)   │ │   Qdrant)    │ │               │
    └───────────────┘ └───────────────┘ └───────────────┘
```

---

## 📅 分阶段开发计划

### 第一阶段：基础设施搭建 (1-2周)

#### 1.1 JDK升级与模块启用
- [ ] 评估JDK 8 → JDK 17升级影响
- [ ] 取消pom.xml中`yudao-module-ai`注释
- [ ] 配置AI相关依赖
- [ ] 导入AI模块SQL脚本

#### 1.2 LLM服务配置
- [ ] 申请DeepSeek/通义千问API密钥
- [ ] 配置`ai_api_key`表
- [ ] 配置AI模型参数
- [ ] 验证基础对话功能

#### 1.3 向量数据库部署
- [ ] 选择向量数据库（推荐Milvus或Qdrant）
- [ ] 部署向量数据库服务
- [ ] 配置Embedding模型连接
- [ ] 测试向量存储与检索

**交付物**：基础AI对话功能可用

---

### 第二阶段：知识库构建 (2-3周)

#### 2.1 生物知识库设计
- [ ] 设计知识库数据表结构
```sql
-- 生物AI知识库表
CREATE TABLE bio_ai_knowledge (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(255) NOT NULL COMMENT '知识库名称',
    description TEXT COMMENT '描述',
    type TINYINT DEFAULT 1 COMMENT '类型：1-植物 2-动物 3-真菌 4-综合',
    model_id BIGINT COMMENT '使用的AI模型ID',
    visibility TINYINT DEFAULT 0 COMMENT '可见性：0-私有 1-公开',
    tenant_id BIGINT DEFAULT 0 COMMENT '租户ID',
    creator VARCHAR(64),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    updater VARCHAR(64),
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted BIT(1) DEFAULT 0
);

-- 知识库文档表
CREATE TABLE bio_ai_knowledge_document (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    knowledge_id BIGINT NOT NULL COMMENT '知识库ID',
    name VARCHAR(255) NOT NULL COMMENT '文档名称',
    content LONGTEXT COMMENT '文档内容',
    url VARCHAR(512) COMMENT '文件URL',
    type VARCHAR(50) COMMENT '类型：pdf/docx/txt/image/video',
    word_count INT DEFAULT 0 COMMENT '字数',
    status TINYINT DEFAULT 0 COMMENT '状态：0-待处理 1-处理中 2-完成 3-失败',
    slice_status TINYINT DEFAULT 0 COMMENT '切片状态',
    slice_num INT DEFAULT 0 COMMENT '切片数量',
    tenant_id BIGINT DEFAULT 0,
    creator VARCHAR(64),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    updater VARCHAR(64),
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted BIT(1) DEFAULT 0
);

-- 知识库段落(向量)表
CREATE TABLE bio_ai_knowledge_segment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    document_id BIGINT NOT NULL COMMENT '文档ID',
    knowledge_id BIGINT NOT NULL COMMENT '知识库ID',
    content TEXT NOT NULL COMMENT '段落内容',
    word_count INT DEFAULT 0 COMMENT '字数',
    vector_id VARCHAR(255) COMMENT '向量数据库中的ID',
    status TINYINT DEFAULT 0 COMMENT '状态',
    tenant_id BIGINT DEFAULT 0,
    creator VARCHAR(64),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    updater VARCHAR(64),
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted BIT(1) DEFAULT 0
);
```

#### 2.2 数据库数据向量化
- [ ] 开发数据同步服务（bio_plants/bio_animals/bio_fungi → 知识库）
- [ ] 实现增量更新机制
- [ ] 物种形态、分布、用途等信息向量化

#### 2.3 文档管理功能
- [ ] 上传PDF/Word文档到知识库
- [ ] 支持图片OCR识别入库
- [ ] 视频字幕提取入库
- [ ] 文档分片与向量化

**交付物**：知识库管理后台、数据向量化服务

---

### 第三阶段：智能对话服务 (2周)

#### 3.1 生物专业对话
- [ ] 创建生物专业Prompt模板
```java
// 系统提示词模板
String SYSTEM_PROMPT = """
你是一个专业的生物多样性领域AI助手，专注于植物学、动物学、真菌学等方面的知识。
你可以：
1. 回答物种相关问题（形态特征、分布区域、保护级别等）
2. 解释生物分类学知识
3. 提供生态保护建议
4. 分析生物多样性数据

请基于提供的知识库信息进行回答，如果不确定，请如实说明。
""";
```

#### 3.2 RAG检索增强
- [ ] 实现知识库上下文检索
- [ ] 多知识库联合检索
- [ ] 相关度排序与过滤
- [ ] 上下文窗口优化

#### 3.3 对话历史管理
- [ ] 会话存储与恢复
- [ ] 多轮对话上下文
- [ ] 对话内容审计

**交付物**：生物专业AI对话界面

---

### 第四阶段：数据分析与报告 (2-3周)

#### 4.1 智能数据分析
- [ ] 物种数量统计分析
- [ ] 分布趋势分析
- [ ] 濒危物种预警
- [ ] 自然语言查询转SQL

#### 4.2 报告自动生成
- [ ] 设计报告模板
```markdown
# {{调查区域}}生物多样性调查报告

## 一、调查概述
- 调查时间：{{start_date}} - {{end_date}}
- 调查区域：{{area}}
- 调查人员：{{surveyors}}

## 二、物种统计
### 2.1 植物资源
- 共记录植物{{plant_count}}种，隶属于{{plant_family_count}}科{{plant_genus_count}}属
- 国家保护植物{{protected_plant_count}}种

### 2.2 动物资源
- 共记录动物{{animal_count}}种
- 国家保护动物{{protected_animal_count}}种

## 三、AI分析建议
{{ai_analysis}}

## 四、保护建议
{{protection_suggestions}}
```

- [ ] 数据自动填充
- [ ] AI生成分析结论
- [ ] PDF/Word导出

**交付物**：自动报告生成功能

---

### 第五阶段：图像识别与高级功能 (2-3周)

#### 5.1 物种图像识别
- [ ] 集成图像识别模型（通义万象/OpenAI Vision）
- [ ] 植物/动物/真菌照片识别
- [ ] 识别结果关联知识库
- [ ] 历史识别记录

#### 5.2 工作流集成
- [ ] AI辅助数据审核
- [ ] 物种信息自动补全
- [ ] 异常数据检测

#### 5.3 高级功能
- [ ] 语音输入支持
- [ ] 多语言支持
- [ ] API对外开放

**交付物**：完整AI模块上线

---

## 🗂️ 模块目录结构

```
yudao-module-bioai/
├── yudao-module-bioai-api/                 # API层
│   └── src/main/java/.../bioai/
│       ├── api/                            # RPC接口定义
│       └── enums/                          # 枚举定义
│
├── yudao-module-bioai-biz/                 # 业务层
│   └── src/main/java/.../bioai/
│       ├── controller/
│       │   ├── admin/                      # 管理后台API
│       │   │   ├── chat/                   # AI对话
│       │   │   ├── knowledge/              # 知识库管理
│       │   │   ├── report/                 # 报告生成
│       │   │   ├── analysis/               # 数据分析
│       │   │   └── image/                  # 图像识别
│       │   └── app/                        # 前台API
│       ├── service/
│       │   ├── chat/                       # 对话服务
│       │   ├── knowledge/                  # 知识库服务
│       │   ├── report/                     # 报告服务
│       │   ├── analysis/                   # 分析服务
│       │   └── image/                      # 图像服务
│       ├── dal/
│       │   ├── dataobject/                 # DO对象
│       │   └── mysql/                      # Mapper
│       └── convert/                        # 对象转换
│
└── pom.xml
```

---

## 🔧 开发环境要求

### 后端环境
- **JDK**: 17 或 21 (升级后)
- **Maven**: 3.8+
- **MySQL**: 8.0+
- **Redis**: 6.0+
- **向量数据库**: Milvus 2.x 或 Qdrant

### 前端环境
- **Node.js**: 18+
- **pnpm**: 8+
- **Vue**: 3.x

### LLM服务 (选择其一)
- **DeepSeek**: 推荐，价格便宜，中文能力强
- **通义千问**: 阿里云，稳定性好
- **OpenAI**: 能力最强，价格较高

---

## 💰 成本估算

### 基础设施成本
| 项目 | 月费用(估) | 说明 |
|------|----------|------|
| 向量数据库 | ¥500-2000 | 云服务或自建 |
| LLM API调用 | ¥100-500 | 按token计费 |
| 服务器升级 | ¥200-500 | 内存/CPU需求增加 |

### 开发人力成本
| 阶段 | 工时(人天) |
|------|----------|
| 第一阶段 | 5-10 |
| 第二阶段 | 10-15 |
| 第三阶段 | 7-10 |
| 第四阶段 | 10-15 |
| 第五阶段 | 10-15 |
| **总计** | **42-65人天** |

---

## 📊 开发里程碑

```
Week 1-2:   ████████████████████████░░░░░░░░░░░░░░░░  基础设施搭建
Week 3-5:   ░░░░░░░░████████████████████████░░░░░░░░  知识库构建
Week 6-7:   ░░░░░░░░░░░░░░░░░░░░░░░░████████████░░░░  智能对话服务
Week 8-10:  ░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░████████  数据分析与报告
Week 11-13: ░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░████  图像识别与高级功能
```

---

## ✅ 开发检查清单

### Phase 1 检查点
- [ ] JDK 17 环境配置完成
- [ ] yudao-module-ai 模块编译通过
- [ ] AI API密钥配置成功
- [ ] 基础对话测试通过

### Phase 2 检查点
- [ ] 向量数据库部署完成
- [ ] 生物数据向量化完成
- [ ] 知识库管理界面可用
- [ ] 文档上传功能正常

### Phase 3 检查点
- [ ] RAG检索准确率>80%
- [ ] 多轮对话功能正常
- [ ] 对话响应时间<3秒

### Phase 4 检查点
- [ ] 数据分析接口完成
- [ ] 报告模板设计完成
- [ ] PDF/Word导出正常

### Phase 5 检查点
- [ ] 图像识别准确率>70%
- [ ] 所有功能集成测试通过
- [ ] 性能压测通过

---

## 📝 后续维护

1. **模型更新**: 定期评估新模型，按需切换
2. **知识库更新**: 设置自动同步任务
3. **成本监控**: 监控API调用量，优化prompt
4. **用户反馈**: 收集问答质量反馈，持续优化

---

## 🔗 参考资源

- [ruoyi-vue-pro AI模块文档](https://doc.iocoder.cn/ai/build/)
- [Spring AI 官方文档](https://docs.spring.io/spring-ai/reference/)
- [DeepSeek API文档](https://platform.deepseek.com/docs)
- [Milvus向量数据库](https://milvus.io/docs)
- [LangChain4J](https://github.com/langchain4j/langchain4j)

---

*文档创建时间: 2024年12月*
*版本: v1.0*
