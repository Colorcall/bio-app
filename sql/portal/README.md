# 门户网站管理模块 SQL 文件说明

## 概述
本目录包含门户网站管理模块的核心SQL文件，用于**新开发者初始化开发环境**或**部署到新环境**。这些文件基于生产环境实际表结构生成，确保完全一致的数据库架构。

## ⚠️ 重要说明
- **这些SQL文件用于新环境部署或新开发者创建全新的开发环境**
- **不适用于已有数据的生产环境（除非是全新租户）**
- **执行前请务必备份数据库**

## 📁 目录结构

### 01_core_schema - 核心架构
- `01_portal_database_schema.sql` - **必需** 门户网站管理模块完整的数据库表结构

### 02_menu_config - 菜单配置  
- `01_portal_complete_menu_import.sql` - **必需** Portal模块菜单和权限导入（包含新闻、网站配置、轮播图）

### 03_sample_data - 示例数据
- `01_sample_data.sql` - **可选** 示例数据，包含网站配置、轮播图、新闻等示例内容

## 🚀 新环境部署指南

### 选项1: 空数据库（推荐用于开发环境）
```bash
# 1. 创建表结构
mysql -u root -p your_database < sql/portal/01_core_schema/01_portal_database_schema.sql

# 2. 导入菜单和权限
mysql -u root -p your_database < sql/portal/02_menu_config/01_portal_complete_menu_import.sql
```
**结果**: 完整的表结构 + 菜单配置，业务表为空

### 选项2: 包含示例数据（推荐用于演示环境）
```bash
# 1-2. 执行选项1的步骤

# 3. 导入示例数据
mysql -u root -p your_database < sql/portal/03_sample_data/01_sample_data.sql
```
**结果**: 完整环境 + 示例网站配置 + 示例轮播图 + 示例新闻

## 📊 模块功能说明

### 1. 网站配置管理 (`portal_website_config`)
管理门户网站的基础配置信息：
- **基本信息**: 网站名称、Logo、简介
- **首页配置**: Banner标题、副标题、保护区简介
- **首页统计卡片**: 4个可配置的统计卡片（标题、描述、图标、图标颜色、背景图）
  - 支持10种图标选择：leaf、trees、users、shield、bird、rabbit、bug、map-pin、calendar、sprout
  - 支持8种预设配色方案，用户在管理后台可视化选择
- **关于页面**: 使命、愿景、核心价值观、成立年份
- **联系信息**: 邮箱、电话、开放时间、地址
- **页脚配置**: 简介、版权信息

**特点**: 
- 按租户隔离，每个租户独立配置
- 唯一键约束 `uk_tenant_id`
- 统计卡片字段命名规则：`stat_card1_*`（注意数字后无下划线，匹配MyBatis驼峰转换）

### 2. 轮播图管理 (`portal_carousel`)
管理首页轮播图和统计卡片：
- **轮播图类型** (`banner`): 首页大图轮播展示
- **统计卡片** (`stat`): 首页统计数据展示卡片
- **支持功能**: 图片、链接、排序、启用/禁用

**特点**:
- 按租户和类型隔离
- 支持排序（`sort` 字段，数字越大越靠前）
- 统计卡片支持自定义图标和颜色

### 3. 新闻管理 (`portal_news`)
管理门户网站新闻内容：
- **内容管理**: 标题、摘要、富文本正文、封面图
- **状态管理**: 草稿、已发布、已下架
- **分类系统**: 保护动态、科研进展、政策法规等
- **标签系统**: JSON数组格式存储多标签
- **浏览统计**: 自动记录浏览次数

**特点**:
- 支持发布时间调度
- 多维度索引优化（状态+发布时间、分类、创建时间）
- 按租户隔离

## 🔐 权限配置

模块包含以下权限点：
- **新闻管理**: `portal:news:query/create/update/delete`
- **网站配置**: `portal:website-config:query/update`
- **轮播图管理**: `portal:carousel:query/create/update/delete`

默认已为**超级管理员**角色（role_id=1, tenant_id=1）分配所有权限。

## 🔧 技术特性

- **多租户架构**: 所有表支持 `tenant_id` 租户隔离
- **审计字段**: 包含创建时间、更新时间、创建者、更新者
- **逻辑删除**: 使用 `deleted` 字段实现软删除
- **字符集**: UTF-8MB4，支持emoji等特殊字符
- **索引优化**: 针对常用查询场景建立复合索引

## 📝 数据迁移注意事项

### 已有环境升级
如果您的环境已经存在portal相关表，但表结构不完整：

1. **检查现有表结构**
```sql
SHOW CREATE TABLE portal_website_config;
SHOW CREATE TABLE portal_carousel;
SHOW CREATE TABLE portal_news;
```

2. **对比差异字段**
比对本目录中的 `01_portal_database_schema.sql` 与您的实际表结构

3. **执行增量更新**
只添加缺失的字段，不要删除现有数据

### 常见问题

**Q: `portal_website_config` 表缺少 `mission/vision/core_values` 字段？**  
A: 这些字段是最新添加的，用于替代原来的 `mission_vision` 字段。如果是旧环境升级，不要直接执行 `01_portal_database_schema.sql`，而是参考 `portal_website_config_extend.sql`（已废弃）或手动添加字段。

**Q: 菜单ID冲突？**  
A: 菜单ID从5087开始。如果您的系统已有这些ID，需要调整SQL中的ID值。

**Q: 超级管理员看不到菜单？**  
A: 确保执行了 `02_menu_config/01_portal_complete_menu_import.sql`，并且 `system_role_menu` 表中有对应记录。

## 🔄 与旧SQL文件的关系

本目录下的旧文件已被新结构替代：
- ❌ `portal_tables.sql` - 已被 `01_core_schema/01_portal_database_schema.sql` 替代
- ❌ `portal_news.sql` - 内容已合并到新架构中
- ❌ `portal_website_config_extend.sql` - 已废弃，字段已整合到主表结构

**建议**: 新部署环境使用新的目录结构，旧文件仅供参考。

## 📚 相关文档

- 后端代码位置: `yudao-module-portal/yudao-module-portal-biz/`
- 前端管理代码: `yudao-ui/yudao-ui-admin-vue3/src/views/portal/`
- React门户代码: `yudao-ui-portal-react/`

## 🎯 完整部署检查清单

- [ ] 数据库表已创建（3张表）
- [ ] 菜单已导入（1个主菜单 + 3个子菜单 + 10个权限点）
- [ ] 超级管理员已分配权限
- [ ] 后端服务已重启
- [ ] 前端管理页面可访问（/website/news, /website/website-config, /website/carousel）
- [ ] React门户可正常展示轮播图和网站配置
- [ ] 文件上传功能正常（租户ID正确传递）

## 📞 技术支持

如遇到问题，请检查：
1. 数据库字符集是否为 UTF8MB4
2. 租户ID是否正确配置
3. 菜单权限是否正确分配
4. 后端日志是否有错误信息
