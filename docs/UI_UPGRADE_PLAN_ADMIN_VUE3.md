---
description: Admin-Vue3 UI 升级开发计划（可持续更新）
---

# Admin-Vue3 UI 升级开发计划（Biodiversity System）

## 0. 范围（Scope）

- **仅覆盖**：`yudao-ui/yudao-ui-admin-vue3`
- **不在本轮覆盖**：`yudao-ui-portal-react`、`yudao-ui-admin-vue2`、`vben`、`uniapp`、`website-vue3`

## 1. 目标（Goals）

- **一致性**：全站视觉语言统一（颜色、字号、间距、圆角、阴影、图标、交互态）。
- **可读性**：浅色/深色模式下，表单、表格、图表均清晰可读（对比度达标）。
- **可复用**：通过“列表页模板化”沉淀通用能力，后续页面改造可复用。
- **不破坏现有机制**：多租户、权限、路由、接口不改（仅 UI/交互与展示层升级）。

## 2. 约束（Non-Goals & Constraints）

- 不进行“跨租户/权限”逻辑调整；不通过仅前端隐藏实现权限。
- 不引入 emoji 作为 UI 图标；统一使用 SVG 图标体系。
- 不大规模重构业务代码；采用渐进式替换（可回滚）。

## 3. 已确认的关键决策（Decisions）

- **首页入口**：`src/views/Home/Index.vue`
- **优先模板化页面**：
  - 物种列表：
    - `src/views/bio/species/animals/index.vue`
    - `src/views/bio/species/plant/index.vue`
    - `src/views/bio/species/fungi/index.vue`
  - 样地列表（待最终确认具体业务定义）：
    - 当前已识别“含样地编号/地点名称”的列表页面（作为首批模板化候选）：
      - `src/views/plant/monitor/tree/index.vue`
      - `src/views/plant/monitor/shrub/index.vue`
      - `src/views/plant/monitor/herb/index.vue`
    - 若后续存在“独立样地/样点/样线管理”页面，将以该页面为最终样地列表模板对象。
- **辅助强调色（Amber/Orange）用途**：仅用于**关键 CTA**（例如新增/提交/发布/导出主按钮、关键引导动作），避免滥用。

## 4. 设计系统（Design System）落地规范

### 4.1 视觉方向

- 主题：自然生态（Biophilic）+ 现代信息密度（Soft UI Evolution）。
- 优先级：**层级与对比度** > 装饰性效果。

### 4.2 颜色策略

- 主色：生态绿（Primary）
- 强调色：Amber/Orange（Accent，仅关键 CTA）
- 语义色：Success/Warning/Danger/Info 保持一致性（统一覆盖 Element Plus token）

### 4.3 Design Tokens（建议）

- 颜色：
  - `--app-primary` / `--app-primary-hover` / `--app-primary-active`
  - `--app-accent` / `--app-accent-hover`
  - `--app-bg` / `--app-surface` / `--app-surface-2`
  - `--app-text` / `--app-text-secondary` / `--app-text-muted`
  - `--app-border` / `--app-divider`
- 形态：
  - `--app-radius-sm/md/lg`
  - `--app-shadow-sm/md`
  - `--app-space-2/3/4/6/8`
- 图表：
  - `--chart-series-1..n`、`--chart-axis`、`--chart-grid`、`--chart-tooltip-bg`

### 4.4 主要落地点（预计会改动的目录）

- 全局样式：`src/styles/`
- 主题/变量：`src/styles/var.css`（或与之等价的主题文件）
- 布局组件：`src/layout/`
- 图表封装：
  - `src/components/Echart/src/Echart.vue`
  - `src/plugins/echarts/index.ts`

## 5. 分阶段改造路线（按优先级执行）

> 每阶段都要做：浅/深色模式检查 + 响应式检查 + 权限态/空态/加载态检查。

### Phase 1：基础建设（Design System + 组件基建）

**目标**：建立全站统一的设计 token 与基础交互规范，为后续模块升级提供可复用基础。

- 任务清单：
  - 统一色板与 token（浅色/深色映射）
  - 覆盖 Element Plus 关键组件视觉：Button/Input/Form/Table/Dialog/Drawer/Tag/Badge
  - 统一 Icon 规则：尺寸（24/20）、线宽、颜色继承、hover/focus
  - 统一 ECharts 主题：legend/tooltip/axis/grid/series palette（light/dark）
  - 统一空态/加载态/错误态组件样式

**交付物**：
- 设计 token 文档（本文件持续维护即可）
- 一套 light/dark 图表主题与示例

**验收标准**：
- 任意页面：表单边框、禁用态、错误态、placeholder 在浅/深色下可辨识
- 关键 CTA（Primary/Accent）可区分，且 Accent 只出现在关键动作

### Phase 2：首页仪表盘升级（`Home/Index.vue`）

**目标**：将系统门面升级为“清晰、专业、可读”的生态数据仪表盘。

- 任务清单：
  - KPI 卡片：层级（标题/数值/辅助信息）与对齐统一
  - 图表区：统一卡片布局、标题栏、筛选/导出动作（如有）
  - 统一 Skeleton/loading、空数据提示、错误提示
  - 深色模式图表可读性（axis/tooltip/legend/series）

**验收标准**：
- 3 秒内可理解：核心指标、趋势、告警/重点区域
- 深色模式下：图表不“灰”、网格线不“糊”、tooltip 文字可读

### Phase 3：列表页模板化（物种列表 + 样地列表）

**目标**：沉淀“搜索区 + 工具栏 + 表格 + 分页 + 详情弹窗/抽屉”的统一模板，形成可复制的页面范式。

- 统一模板规范（必须具备）：
  - 搜索区：可折叠（基础条件/高级条件），按钮区固定（搜索/重置）
  - 工具栏：新增/导入/导出/批量操作（关键 CTA 可用 Accent）
  - 表格：密度、表头、操作列、空态、loading、分页位置一致
  - 详情：抽屉/弹窗的标题、分区、底部操作按钮一致

- 首批落地页面：
  - 物种列表：
    - `src/views/bio/species/animals/index.vue`
    - `src/views/bio/species/plant/index.vue`
    - `src/views/bio/species/fungi/index.vue`
  - 样地列表（候选）：
    - `src/views/plant/monitor/tree/index.vue`
    - `src/views/plant/monitor/shrub/index.vue`
    - `src/views/plant/monitor/herb/index.vue`

- 关键沉淀（建议做成可复用组件/组合式 hooks）：
  - Query 状态缓存（返回列表保持条件）
  - Table 密度切换（compact/normal）
  - 列设置（显示/隐藏/排序）
  - 权限态：无权限按钮禁用 + tooltip 解释（不依赖仅隐藏）

**验收标准**：
- 同一类列表页具有统一的布局与交互（搜索区、工具栏、表格、分页一致）
- 关键 CTA 风格一致且突出；非关键按钮不喧宾夺主

### Phase 4：WebGIS UI 升级

**目标**：强交互地图页面的“面板布局、工具、Legend、图层控制”统一风格与可用性。

- 任务清单：
  - 左右面板：宽度/分区/折叠/滚动一致
  - 图层控制：开关/透明度/排序/加载态一致
  - Legend：符号预览、文字对齐、loading/空态一致
  - 工具按钮：测距/测面/筛选/查询等交互一致

**验收标准**：
- 常用工具 1 次点击可达；面板折叠无抖动
- 深色模式下图层/Legend 对比度足够

### Phase 5：Bio-AI UI 升级

**目标**：让 AI 工作台/对话/报告页面更“可读、可复盘、可导出”。

- 任务清单：
  - Chat：消息样式、引用/来源、代码块、表格、复制/导出按钮
  - Workbench：三栏布局一致性、侧栏/面板可折叠
  - 报告：章节结构、关键结论卡片、图表与结论关联

**验收标准**：
- 长内容阅读体验良好（字号/行距/对比度/代码块）
- 引用与证据链展示清晰

### Phase 6：测试与发布（持续贯穿）

- 测试清单：
  - 浅色/深色：对比度、边框、禁用态、错误态
  - 响应式：表格横向滚动/卡片化策略
  - 权限态：菜单/按钮/页面的无权限表现一致
  - 多租户：tenant 切换后 UI 不错乱，接口参数不受影响

- 回滚策略：
  - 每个 Phase 独立提交与可回滚点
  - 关键页面截图对比（视觉回归）

## 6. 工作分解（可直接复制到迭代看板）

### Epic A：Design System（Phase 1）
- A1：定义 token（light/dark）
- A2：Element Plus 主题覆盖（Button/Input/Form/Table/Dialog/Drawer）
- A3：统一 Icon 规范与资源整理
- A4：ECharts 主题统一（light/dark）
- A5：Empty/Loading/Error 统一

### Epic B：Home Dashboard（Phase 2）
- B1：KPI 卡片组件化
- B2：图表卡片结构统一
- B3：空态/加载态/错误态接入

### Epic C：List Template（Phase 3）
- C1：SearchPanel（可折叠）
- C2：TableToolbar（列设置/密度/批量操作）
- C3：ListPage Layout 模板
- C4：落地物种列表（三个入口）
- C5：落地样地列表（候选三个入口）

### Epic D：WebGIS（Phase 4）
- D1：Panel UI 统一
- D2：Layer Control UI 统一
- D3：Legend UI 统一

### Epic E：Bio-AI（Phase 5）
- E1：Chat UI（消息/引用/代码块/表格/导出）
- E2：Workbench UI（三栏布局/面板）
- E3：Report UI（报告模板）

## 7. 进度跟踪（勾选清单）

- [ ] Phase 1 完成
- [ ] Phase 2 完成
- [ ] Phase 3 完成（物种列表）
- [ ] Phase 3 完成（样地列表）
- [ ] Phase 4 完成
- [ ] Phase 5 完成
- [ ] Phase 6 全量回归完成

## 8. 备注与待确认

- 样地列表：若存在“独立样地管理”模块页面，请补充路由/页面路径，本计划将以其作为最终样地模板。
