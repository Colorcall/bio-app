# 跨租户数据整合、共享与分析模块开发方案

## 📋 方案概述

### 背景分析

本系统是基于 `ruoyi-vue-pro` 框架构建的**多租户生物多样性管理系统**，采用列级租户隔离（`tenant_id` 字段）实现数据隔离。

**当前架构特点**：
- **Tenant 1（系统租户）** 通常作为系统超级管理员租户（实际以 `tenant_id=1` 为准；不建议在业务代码中硬编码，应由配置/权限控制兜底）
- **数据隔离机制**：MyBatis Plus `TenantLineHandler` 自动注入 `tenant_id` 过滤条件
- **忽略租户表**：分类体系表（界/门/纲/目/科/属）为全局共享数据
- **AI服务**：独立的 Python FastAPI 微服务，支持知识库、RAG对话、Text-to-SQL

### 需求目标

实现跨租户数据**整合**、**共享**和**分析**功能，使 Tenant 1（超级管理员）能够：
- 🔗 **整合**：汇总查看所有租户的生物多样性数据
- 📤 **共享**：将标准数据分发给指定租户，或允许租户从公共库引入
- 📊 **分析**：对多租户数据进行跨域统计分析和AI智能洞察

### 范围与非目标（建议明确）

**范围（Scope）**：
- 跨租户只读汇总与统计（Tenant 1）
- 公共物种库（Tenant 1 维护），支持租户侧检索与“复制引入”
- 数据分发/引入的全流程审计与可追溯
- 为 AI 服务提供跨租户分析所需的、受控的聚合数据接口

**非目标（Non-Goals）**：
- 不做“跨租户直接写入/编辑他租户业务表”的能力（仅允许复制/分发形成目标租户自己的数据副本）
- 不做“实时双向同步”（先提供可选的手动同步/差异检测，后续再演进）
- 不绕过现有权限体系（菜单权限、数据权限、租户隔离仍然生效）

### 术语与约束

- **系统租户**：具备跨租户能力的租户（默认 Tenant 1），最终以权限和配置为准
- **公共库**：可被多租户检索、但只允许系统租户发布/下架的标准数据集合
- **分发（PUSH）**：系统租户将公共数据复制到目标租户
- **引入（PULL）**：目标租户从公共库选择数据复制
- **复制模式**：复制后形成目标租户独立数据；后续如需更新，通过“同步/重新引入”完成

---

## 🏗️ 现有系统架构分析

### 1. 多租户框架

| 组件 | 文件路径 | 功能 |
|------|----------|------|
| TenantContextHolder | `yudao-framework/.../tenant/core/context/` | ThreadLocal存储当前租户ID |
| TenantDatabaseInterceptor | `yudao-framework/.../tenant/core/db/` | SQL自动注入tenant_id条件 |
| TenantIgnore | `yudao-framework/.../tenant/core/aop/` | 注解标记忽略租户过滤 |
| TenantBaseDO | `yudao-framework/.../tenant/core/db/` | 带tenant_id的基础实体类 |

### 2. 数据模型结构

| 模块 | 主要数据表 | 租户隔离 | 说明 |
|------|-----------|----------|------|
| **Bio** | bio_animals, bio_plants, bio_fungi | ✅ 是 | 物种名录 |
| **Bio** | bio_classification | ❌ 否 | 分类体系（全局共享） |
| **Bio** | bio_images, bio_videos | ✅ 是 | 媒体资源 |
| **Animal** | bird_observation_event, mammal_monitor | ✅ 是 | 动物监测记录 |
| **Plant** | plant_monitor_* | ✅ 是 | 植物监测记录 |
| **WebGIS** | webgis_layer, webgis_datasource | ✅ 是 | 地图图层配置 |

### 3. AI服务能力（bio-ai-service）

| 模块 | 功能 | 租户支持 |
|------|------|----------|
| knowledge | 文档上传、向量化、检索 | ✅ 按tenant_id分区 |
| chat | 基于知识库的智能问答 | ✅ 租户隔离 |
| data_chat | Text-to-SQL自然语言查询 | ✅ 租户隔离 |
| analysis | 生物数据智能分析 | ✅ 租户隔离 |
| workflow | Agent工作流编排 | ✅ 租户隔离 |

---

## 🎯 新模块功能设计

### 模块名称：`yudao-module-data-hub`（数据中心）

### 功能架构图

```
┌─────────────────────────────────────────────────────────────────────────┐
│                        数据中心模块 (data-hub)                           │
├─────────────────────────────────────────────────────────────────────────┤
│  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐         │
│  │   数据整合层     │  │   数据共享层     │  │   数据分析层     │         │
│  │ • 跨租户查询     │  │ • 公共数据库     │  │ • 跨域统计       │         │
│  │ • 数据汇总      │  │ • 数据分发      │  │ • AI洞察        │         │
│  │ • 数据合并      │  │ • 数据引入      │  │ • 趋势预测       │         │
│  │ • 冲突检测      │  │ • 同步管理      │  │ • 对比分析       │         │
│  └─────────────────┘  └─────────────────┘  └─────────────────┘         │
├─────────────────────────────────────────────────────────────────────────┤
│                        权限控制层                                        │
│  • 仅 Tenant 1 可访问跨租户数据                                          │
│  • 租户可配置数据共享意愿                                                 │
│  • 操作审计日志                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 📦 功能一：数据整合

### 1.1 跨租户数据查询

**目标**：允许 Tenant 1 查看所有租户的生物数据汇总

**技术方案**：新增 `@CrossTenantQuery` 注解 + AOP切面。

设计原则：
- **优先复用框架能力**：框架已提供 `TenantUtils.executeIgnore(...)` 与 `@TenantIgnore`。
- **严格权限校验**：仅允许“系统租户 + 具备菜单权限”的请求进入忽略租户逻辑。
- **缩小忽略范围**：仅包裹必要的查询代码块，不在 Controller 级别全局打开。

```java
// 跨租户查询注解
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface CrossTenantQuery {
    boolean requireSystemTenant() default true;
}

// AOP切面（建议仅用于 Service 层；Controller 层仍保持 tenant 过滤）
@Aspect
@Component
public class CrossTenantAspect {
    @Around("@annotation(crossTenantQuery)")
    public Object handleCrossTenant(ProceedingJoinPoint joinPoint, 
                                     CrossTenantQuery query) {
        Long currentTenant = TenantContextHolder.getTenantId();
        if (query.requireSystemTenant() && !java.util.Objects.equals(currentTenant, 1L)) {
            throw new ServiceException(CROSS_TENANT_NOT_ALLOWED);
        }
        return TenantUtils.executeIgnore(() -> {
            try {
                return joinPoint.proceed();
            } catch (Throwable ex) {
                throw new RuntimeException(ex);
            }
        });
    }
}
```

补充说明：
- `TenantUtils.executeIgnore(...)` 会自动恢复 ignore 状态，避免并发/线程复用场景遗漏恢复。
- `TenantContextHolder.getTenantId()` 可能为 `null`（极端情况下），生产代码建议使用 `getRequiredTenantId()` 或统一的安全工具类做兜底。

### 1.2 API设计

| 接口 | 方法 | 说明 |
|------|------|------|
| `/admin-api/data-hub/overview` | GET | 全局数据概览 |
| `/admin-api/data-hub/tenants/stats` | GET | 各租户数据统计 |
| `/admin-api/data-hub/species/cross-tenant` | GET | 跨租户物种列表（仅系统租户） |
| `/admin-api/data-hub/monitoring/cross-tenant` | GET | 跨租户监测数据（仅系统租户） |

建议补齐统一的分页与筛选能力：
- `tenantIds`：可选，限定统计/列表的租户范围
- `keywords`：物种名称/拉丁名/别名模糊查询
- `type`：animal/plant/fungi
- `pageNo/pageSize`：避免大结果集

### 1.3 数据汇总统计

```java
@Data
public class CrossTenantOverviewVO {
    private Integer totalTenants;           // 租户总数
    private Integer totalSpecies;           // 物种总数
    private Integer totalAnimals;           // 动物物种数
    private Integer totalPlants;            // 植物物种数
    private Integer totalFungi;             // 真菌物种数
    private Integer totalMonitorRecords;    // 监测记录总数
    private Integer totalProtectedSpecies;  // 保护物种总数
    private List<TenantStatsVO> tenantStats; // 各租户统计
}

@Data
public class TenantStatsVO {
    private Long tenantId;
    private String tenantName;
    private Integer speciesCount;
    private Integer monitorCount;
    private LocalDateTime lastUpdateTime;
}
```

---

## 📦 功能二：数据共享

### 2.1 公共数据库（基于现有提案扩展）

**核心概念**：
- **公共库**：Tenant 1 维护的标准物种数据
- **分发**：管理员将公共数据复制到指定租户
- **引入**：租户主动从公共库选择数据复制

**数据库设计**（建议增强“可追溯 + 可同步”能力）：

关键点：
- **公共库表建议设置为“忽略租户表”**（全租户可检索），并增加 `publisher_tenant_id` 记录发布方。
- **复制后的目标数据需要可追溯**：建议增加“来源映射表”，便于后续同步/冲突检测。

落地方式（与现有框架对齐）：
- 在 `application.yaml`（或对应环境配置）中配置 `yudao.tenant.ignore-tables`：

```yaml
yudao:
  tenant:
    ignore-tables:
      - data_hub_public_species
```

说明：
- 公共库表不建议包含 `tenant_id` 字段（因为它本质上是“可被全租户检索”的共享表）。
- 对于“日志/映射/配置”等表，是否需要 `tenant_id` 取决于检索范围：
  - `data_hub_sharing_config`：建议保留 `tenant_id`（每租户一行），不加入 ignore。
  - `data_hub_distribution_log`：建议保留 `tenant_id`（操作租户），不加入 ignore。
  - `data_hub_species_mapping`：通常包含 `source_tenant_id/target_tenant_id`，可不加 ignore，避免被误用作公共检索表。

```sql
-- 公共物种标记表
CREATE TABLE data_hub_public_species (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    species_type VARCHAR(20) NOT NULL COMMENT '物种类型: animal/plant/fungi',
    species_id BIGINT NOT NULL COMMENT '原始物种ID',
    is_public TINYINT DEFAULT 1 COMMENT '是否公开',
    publish_time DATETIME COMMENT '发布时间',
    publisher_tenant_id BIGINT NOT NULL COMMENT '发布租户（通常=1）',
    creator BIGINT COMMENT '发布者',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_species (species_type, species_id)
) COMMENT '公共物种库';

-- 数据分发记录表
CREATE TABLE data_hub_distribution_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    source_tenant_id BIGINT NOT NULL COMMENT '源租户ID',
    target_tenant_id BIGINT NOT NULL COMMENT '目标租户ID',
    species_type VARCHAR(20) NOT NULL,
    source_species_id BIGINT NOT NULL COMMENT '源物种ID',
    target_species_id BIGINT COMMENT '目标物种ID（复制后）',
    distribution_type VARCHAR(20) COMMENT 'PUSH/PULL',
    status VARCHAR(20) COMMENT 'PENDING/SUCCESS/FAILED',
    error_msg VARCHAR(512) COMMENT '失败原因',
    operator_user_id BIGINT COMMENT '操作人',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    tenant_id BIGINT COMMENT '操作租户'
) COMMENT '数据分发日志';

-- 来源映射表（用于追溯/同步/去重）
CREATE TABLE data_hub_species_mapping (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    source_tenant_id BIGINT NOT NULL COMMENT '源租户ID（公共库通常=1）',
    source_species_id BIGINT NOT NULL COMMENT '源物种ID',
    target_tenant_id BIGINT NOT NULL COMMENT '目标租户ID',
    target_species_id BIGINT NOT NULL COMMENT '目标物种ID',
    species_type VARCHAR(20) NOT NULL COMMENT 'animal/plant/fungi',
    last_sync_time DATETIME COMMENT '最近同步时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_mapping (source_tenant_id, source_species_id, target_tenant_id, species_type)
) COMMENT '公共库到租户的物种映射表';

-- 租户数据共享配置表
CREATE TABLE data_hub_sharing_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    allow_public_query TINYINT DEFAULT 0 COMMENT '允许公共查询',
    allow_data_export TINYINT DEFAULT 0 COMMENT '允许数据导出',
    share_species TINYINT DEFAULT 0 COMMENT '共享物种数据',
    share_monitoring TINYINT DEFAULT 0 COMMENT '共享监测数据',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tenant (tenant_id)
) COMMENT '租户共享配置';

### 2.2 API设计

| 接口 | 方法 | 说明 |
|------|------|------|
| `/admin-api/data-hub/public/species/page` | GET | 查询公共物种库 |
| `/admin-api/data-hub/public/species/publish` | POST | 发布物种到公共库 |
| `/admin-api/data-hub/public/species/import` | POST | 从公共库引入物种 |
| `/admin-api/data-hub/distribution/push` | POST | 推送数据到租户 |
| `/admin-api/data-hub/sharing/config` | GET/PUT | 共享配置管理 |

### 2.3 数据复制流程

```
┌──────────────┐     发布      ┌──────────────┐     引入      ┌──────────────┐
│  Tenant 1    │ ───────────▶ │   公共库      │ ◀─────────── │  Tenant N    │
│  (标准数据)   │              │ (标记表)     │              │  (复制副本)   │
└──────────────┘              └──────────────┘              └──────────────┘
      │                              │                              │
      │         直接分发              │                              │
      └──────────────────────────────┴──────────────────────────────┘
```

建议补齐“冲突策略”（复制前判定）：
- **唯一键去重**：基于（物种类型 + 拉丁名/学名 + 关键分类层级）或系统内定义的唯一标识字段
- **冲突处理**：
  - `SKIP`：已存在则跳过，仅记录日志
  - `RENAME`：已存在则提示用户选择是否以“(公共库)”后缀引入
  - `OVERRIDE`：仅系统租户允许，覆盖目标租户同名记录（高风险，默认关闭）

---

## 📦 功能三：数据分析

### 3.1 跨租户统计分析

**Java后端接口**：
```java
@RestController
@RequestMapping("/admin-api/data-hub/analysis")
public class DataHubAnalysisController {

    @GetMapping("/species-distribution")
    @CrossTenantQuery
    @PreAuthorize("@ss.hasPermission('data-hub:analysis:query')")
    public CommonResult<SpeciesDistributionVO> getSpeciesDistribution() {
        // 统计各租户物种分布
    }

    @GetMapping("/protection-level-stats")
    @CrossTenantQuery
    public CommonResult<List<ProtectionLevelStatsVO>> getProtectionLevelStats() {
        // 统计保护级别分布
    }

    @GetMapping("/monitoring-trend")
    @CrossTenantQuery
    public CommonResult<MonitoringTrendVO> getMonitoringTrend(
        @RequestParam(required = false) List<Long> tenantIds,
        @RequestParam String startDate,
        @RequestParam String endDate
    ) {
        // 监测数据趋势分析
    }

    @PostMapping("/aggregate")
    @CrossTenantQuery
    @PreAuthorize("@ss.hasPermission('data-hub:analysis:query')")
    public CommonResult<CrossTenantAggregateRespVO> aggregate(
        @RequestBody CrossTenantAggregateReqVO reqVO) {
        // 面向 AI 服务的聚合接口：一次性返回跨租户聚合数据（避免 AI 侧逐租户循环调用）
    }
}
```

聚合接口建议（面向 AI/报表场景）：

```java
@Data
public class CrossTenantAggregateReqVO {
    private List<Long> tenantIds;
    private List<String> dataTypes; // species/monitoring/protection/webgis 等
    private String startDate;
    private String endDate;
}

@Data
public class CrossTenantAggregateRespVO {
    private List<TenantAggregateVO> tenants;
}

@Data
public class TenantAggregateVO {
    private Long tenantId;
    private String tenantName;
    private Map<String, Object> metrics;
}
```

接口输出建议保持“聚合结果”，避免直接返回大列表明细（控制数据量与敏感字段）。

### 3.2 AI智能分析（扩展bio-ai-service）

**新增跨租户分析能力**：

```python
# bio-ai-service/app/api/v1/cross_tenant_analysis.py

@router.post("/cross-tenant/analyze")
async def cross_tenant_analyze(
    request: CrossTenantAnalysisRequest,
    token: TokenPayload = Depends(verify_token)
):
    """跨租户数据智能分析"""
    # 验证是否为系统租户
    if token.tenant_id != 1:
        raise HTTPException(403, "仅系统租户可执行跨租户分析")
    
    # 调用 Java 后端提供的聚合接口（由后端统一做 TenantIgnore + 权限 + 审计）
    all_data = await fetch_cross_tenant_aggregate(
        tenant_ids=request.tenant_ids,
        data_types=request.data_types,
        token=request.java_token
    )
    
    # AI分析
    analysis = await llm.analyze_cross_tenant(
        data=all_data,
        question=request.question,
        analysis_type=request.analysis_type
    )
    
    return CommonResult.success(analysis)
```

**分析场景**：

| 场景 | 说明 | 输出 |
|------|------|------|
| 物种多样性对比 | 对比不同保护区的物种丰富度 | 雷达图 + 文字分析 |
| 濒危物种分布 | 统计各保护区濒危物种情况 | 热力图 + 预警 |
| 监测数据趋势 | 分析多年监测数据变化趋势 | 折线图 + 预测 |
| 区域生态评估 | 综合评估区域生态健康状况 | 评分 + 建议 |

### 3.3 可视化大屏

**前端组件**（Vue3 + ECharts）：
- 全国/区域地图展示各保护区位置
- 物种数量柱状图对比
- 监测趋势折线图
- 保护级别饼图
- 实时数据滚动

---

## 🔐 权限设计

### 新增权限标识

```sql
-- 数据中心菜单
INSERT INTO system_menu (name, permission, type, sort, parent_id, path, component) VALUES
('数据中心', '', 1, 80, 0, '/data-hub', NULL),
('数据概览', 'data-hub:overview:query', 2, 1, /* parent_id=数据中心菜单ID */ 0, 'overview', 'dataHub/overview/index'),
('跨租户查询', 'data-hub:cross-tenant:query', 2, 2, /* parent_id=数据中心菜单ID */ 0, 'cross-tenant', 'dataHub/crossTenant/index'),
('公共数据库', 'data-hub:public:query', 2, 3, /* parent_id=数据中心菜单ID */ 0, 'public', 'dataHub/public/index'),
('数据分发', 'data-hub:distribution:manage', 2, 4, /* parent_id=数据中心菜单ID */ 0, 'distribution', 'dataHub/distribution/index'),
('跨域分析', 'data-hub:analysis:query', 2, 5, /* parent_id=数据中心菜单ID */ 0, 'analysis', 'dataHub/analysis/index'),
('共享配置', 'data-hub:sharing:manage', 2, 6, /* parent_id=数据中心菜单ID */ 0, 'sharing', 'dataHub/sharing/index');
```

### 权限控制策略

 | 角色 | 权限 |
 |------|------|
 | 系统管理员 (Tenant 1) | 全部功能 |
 | 租户管理员 | 查询公共库、引入数据、配置本租户共享 |
 | 普通用户 | 无权限（需要单独授权） |

---

## 🛡️ 安全边界（强制要求）

目标：**任何跨租户读取/聚合都必须在后端显式授权**，不能仅依赖前端隐藏菜单或约定。

建议强制条件：
- **租户维度**：仅允许“系统租户”执行跨租户接口（默认 Tenant 1；最终以配置/权限为准）
- **权限维度**：必须同时具备对应 `permission`（例如 `data-hub:cross-tenant:query` / `data-hub:analysis:query`）
- **接口维度**：对跨租户接口统一加 `@PreAuthorize`，并在 Service 内用 `TenantUtils.executeIgnore(...)` 缩小忽略租户范围

数据权限（行级/部门）说明：
- 若系统管理员需要“跨租户全量统计”，应明确是否需要绕过部门数据权限。建议在方案中定义两档：
  - `GLOBAL_AGGREGATE`：仅系统管理员可用，忽略部门数据权限（用于全局治理/监管统计）
  - `SCOPED_AGGREGATE`：仍保留数据权限注入（用于在系统租户内以普通账号查看）

---

## 🧾 审计与合规（强制要求）

目标：确保所有跨租户行为 **可追溯、可复盘、可告警**。

建议做法：
- 对以下操作统一记录操作日志：
  - 跨租户查询/聚合：`/admin-api/data-hub/*/cross-tenant`、`/admin-api/data-hub/analysis/aggregate`
  - 公共库发布/下架：`/admin-api/data-hub/public/species/publish`
  - 分发/引入：`/admin-api/data-hub/distribution/push`、`/admin-api/data-hub/public/species/import`
- 日志层：使用现有 `@OperateLog`（或等效机制）记录“谁在什么时候对哪些租户/哪些数据做了什么”
- 业务层：分发/引入必须写入 `data_hub_distribution_log`，用于长期留存与问题排查

日志字段建议（最小集合）：
- `operator_user_id`、`operator_tenant_id`
- `action`（OVERVIEW/CROSS_TENANT_QUERY/PUBLISH/UNPUBLISH/PUSH/PULL/AGGREGATE）
- `target_tenant_id`（如有）
- `resource_type/resource_id`（如 species）
- `request_params`（脱敏）
- `result_status`、`error_msg`
- `elapsed_ms`

告警建议：
- 跨租户聚合接口：QPS/响应时间阈值告警
- 分发/引入：失败率告警（按租户/按类型统计）

---

## 📂 项目结构

```
yudao-module-data-hub/
├── yudao-module-data-hub-api/
│   └── src/main/java/.../datahub/
│       └── enums/
│           └── DataHubErrorCodeConstants.java
│
└── yudao-module-data-hub-biz/
    └── src/main/java/.../datahub/
        ├── controller/admin/
        │   ├── DataHubOverviewController.java
        │   ├── CrossTenantQueryController.java
        │   ├── PublicSpeciesController.java
        │   ├── DataDistributionController.java
        │   └── CrossTenantAnalysisController.java
        │
        ├── service/
        │   ├── CrossTenantQueryService.java
        │   ├── PublicSpeciesService.java
        │   ├── DataDistributionService.java
        │   └── SharingConfigService.java
        │
        ├── dal/
        │   ├── dataobject/
        │   │   ├── PublicSpeciesDO.java
        │   │   ├── DistributionLogDO.java
        │   │   └── SharingConfigDO.java
        │   └── mysql/
        │       ├── PublicSpeciesMapper.java
        │       ├── DistributionLogMapper.java
        │       └── SharingConfigMapper.java
        │
        └── framework/
            └── crosstenant/
                ├── CrossTenantQuery.java
                └── CrossTenantAspect.java
```

---

## 📅 开发计划

### Phase 1: 基础框架 (3天)

| 任务 | 说明 | 交付物 |
|------|------|--------|
| 创建模块 | 新建 yudao-module-data-hub | 模块骨架 |
| 跨租户注解 | @CrossTenantQuery + AOP | 切面实现 |
| 数据库设计 | 创建新表 | SQL脚本 |
| 权限配置 | 菜单和权限SQL | 权限脚本 |

### Phase 2: 数据整合 (4天)

| 任务 | 说明 | 交付物 |
|------|------|--------|
| 概览接口 | 全局数据统计 | API + Service |
| 跨租户查询 | 物种/监测数据查询 | API + 前端页面 |
| 租户统计 | 各租户数据对比 | 统计图表 |

### Phase 3: 数据共享 (5天)

| 任务 | 说明 | 交付物 |
|------|------|--------|
| 公共库管理 | 发布/下架物种 | API + 前端 |
| 数据引入 | 从公共库复制数据 | 复制逻辑 |
| 数据分发 | 推送到指定租户 | 分发逻辑 |
| 共享配置 | 租户共享意愿管理 | 配置页面 |

### Phase 4: 数据分析 (5天)

| 任务 | 说明 | 交付物 |
|------|------|--------|
| 统计分析API | 跨租户统计接口 | Java API |
| AI分析集成 | 扩展bio-ai-service | Python API |
| 可视化大屏 | ECharts图表 | Vue组件 |
| 分析报告 | 生成分析报告PDF | 报告模板 |

### Phase 5: 测试与部署 (3天)

| 任务 | 说明 | 交付物 |
|------|------|--------|
| 单元测试 | Service层测试 | 测试用例 |
| 集成测试 | 完整流程测试 | 测试报告 |
| 文档更新 | README + API文档 | 文档 |
| 部署验证 | 生产环境部署 | 部署清单 |

**总计：约 20 人天**

---

## 🔧 技术要点

### 1. 跨租户查询性能优化

```java
// 使用分页查询避免大数据量
@CrossTenantQuery
public PageResult<SpeciesVO> getCrossTenantSpecies(PageParam param) {
    // 使用租户ID索引优化
    return speciesMapper.selectCrossTenantPage(param);
}

// Mapper层添加强制索引
<select id="selectCrossTenantPage">
    SELECT * FROM bio_animals FORCE INDEX (idx_tenant_id)
    WHERE deleted = 0
    ORDER BY tenant_id, create_time DESC
</select>
```

### 2. 数据复制一致性

```java
@Transactional(rollbackFor = Exception.class)
public Long importFromPublic(Long speciesId, String speciesType) {
    // 1. 查询源数据（忽略租户）
    Object sourceData = TenantUtils.executeIgnore(() -> getSpeciesById(speciesId, speciesType));
    
    // 2. 检查重复
    if (existsByName(sourceData.getName())) {
        throw new ServiceException(SPECIES_ALREADY_EXISTS);
    }
    
    // 3. 复制数据（自动设置当前租户ID）
    Long newId = copySpecies(sourceData);
    
    // 4. 记录分发日志
    logDistribution(speciesId, newId, "PULL");
    
    return newId;
}
```

### 3. AI服务扩展

```python
# 新增跨租户数据获取函数
async def fetch_cross_tenant_aggregate(
    tenant_ids: List[int],
    data_types: List[str],
    token: str
) -> Dict:
    """调用 Java 聚合接口获取跨租户数据（仅系统租户 + 指定权限）"""
    headers = {
        "Authorization": f"Bearer {token}",
    }
    resp = await http_client.post(
        f"{JAVA_API}/admin-api/data-hub/analysis/aggregate",
        headers=headers,
        json={"tenantIds": tenant_ids, "dataTypes": data_types}
    )
    return resp.json()
```

---

## ⚠️ 注意事项

1. **数据安全**：跨租户查询必须严格限制在 Tenant 1
2. **性能监控**：跨租户大数据查询需添加慢查询监控
3. **审计日志**：所有跨租户操作必须记录审计日志
4. **数据一致性**：分发/引入操作使用事务保证一致性
5. **缓存策略**：跨租户统计数据可适当缓存（5-10分钟）

---

## 📚 相关文档

- [MULTI_TENANT_SHARING_PROPOSAL.md](../MULTI_TENANT_SHARING_PROPOSAL.md) - 原始共享方案
- [AI_MICROSERVICE_ARCHITECTURE_PLAN.md](./AI_MICROSERVICE_ARCHITECTURE_PLAN.md) - AI服务架构
- [TENANT_PERMISSION_GUIDE.md](../sql/TENANT_PERMISSION_GUIDE.md) - 租户权限指南

---

**文档版本**: v1.0  
**创建日期**: 2026-01-10  
**维护者**: 系统架构组
