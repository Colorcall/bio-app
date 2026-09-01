# Bio-AI 模块数据库脚本

本目录包含生物AI智能分析模块的所有数据库初始化脚本。

## 文件说明

| 文件 | 说明 |
|------|------|
| `00_bio_ai_complete_import.sql` | 完整导入脚本（一键执行） |
| `01_bio_ai_schema.sql` | 数据库表结构定义（9张表） |
| `02_bio_ai_menu.sql` | 菜单配置（支持租户套餐授权） |
| `03_bio_ai_role_permission.sql` | 角色权限配置 |
| `04_bio_ai_sample_data.sql` | 示例数据（可选） |

## 数据库表结构

| 表名 | 说明 |
|------|------|
| `bio_ai_api_key` | API密钥管理表 |
| `bio_ai_model_config` | 模型配置表 |
| `bio_ai_knowledge_base` | 知识库表 |
| `bio_ai_document` | 文档表 |
| `bio_ai_conversation` | 会话表 |
| `bio_ai_message` | 消息表 |
| `bio_ai_datasource` | 数据源表 |
| `bio_ai_report` | 分析报告表 |
| `bio_ai_query_history` | 查询历史表 |

## 使用方法

### 方式1: 完整导入（推荐）

```bash
cd /path/to/BiodiveristySystem/sql/BioAI
mysql -u root -p123456 -D ruoyi_vue_pro < 00_bio_ai_complete_import.sql
```

### 方式2: 分步导入

```bash
# 1. 创建表结构
mysql -u root -p123456 -D ruoyi_vue_pro < 01_bio_ai_schema.sql

# 2. 导入菜单配置
mysql -u root -p123456 -D ruoyi_vue_pro < 02_bio_ai_menu.sql

# 3. 配置角色权限
mysql -u root -p123456 -D ruoyi_vue_pro < 03_bio_ai_role_permission.sql

# 4. 导入示例数据（可选）
mysql -u root -p123456 -D ruoyi_vue_pro < 04_bio_ai_sample_data.sql
```

## 菜单结构

```
生物AI (5100)
├── 智能对话 (5101)
│   ├── 新建对话 (5102)
│   └── 对话记录 (5103)
├── 知识库管理 (5110)
│   ├── 知识库列表 (5111)
│   ├── 文档管理 (5116)
│   └── 知识搜索 (5170)
├── 数据对话 (5120)
│   ├── 数据源管理 (5121)
│   ├── 数据问答 (5126)
│   └── BI智能分析 (5128)
├── 模型配置 (5130)
│   ├── API密钥 (5131)
│   ├── 模型管理 (5136)
│   └── 参数设置 (5139)
├── 数据分析 (5142)
│   ├── 快速分析 (5143)
│   ├── 数据指标 (5145)
│   └── 趋势分析 (5147)
├── 分析报告 (5150)
│   ├── 报告列表 (5151)
│   ├── 生成报告 (5154)
│   └── 报告模板 (5156)
├── 工作流管理 (5160)
│   ├── 工作流列表 (5161)
│   ├── 工作流设计 (5166)
│   └── 执行记录 (5168)
└── AI工作台 (5175)
```

## 多租户支持

所有表都包含 `tenant_id` 字段，支持多租户数据隔离。在租户套餐中可以授权"生物AI"模块给特定租户。

## 注意事项

1. 执行前请确保已连接到正确的数据库 (`ruoyi_vue_pro`)
2. 菜单ID范围: 5100-5180
3. 表结构支持软删除 (`deleted` 字段)
4. API密钥和数据源密码建议在生产环境中加密存储
