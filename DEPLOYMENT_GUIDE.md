# 生物多样性系统 - 完整部署指南

## 📋 目录
1. [快速开始](#快速开始) ⚡
2. [环境要求](#环境要求)
3. [数据库初始化](#数据库初始化)
4. [后端部署](#后端部署)
5. [前端部署](#前端部署)
6. [验证测试](#验证测试)
7. [常见问题](#常见问题)

---

## ⚡ 快速开始

**适合全新环境的一键部署流程**

### 前置条件
- ✅ 已安装 JDK 1.8+, Maven 3.6+, Node.js 16+, MySQL 5.7+
- ✅ MySQL root密码为 `123456` (或修改 `reset_database.sh` 中的配置)
- ✅ Redis 已启动 (可选，建议安装)

### 系统架构概览
```
生物多样性系统
├── 后端服务 (端口 48080)
│   ├── Bio模块 - 物种名录管理（植物/动物/真菌）
│   ├── Plant模块 - 植物监测（乔木/灌木/草本）
│   ├── Animal模块 - 动物监测（鸟类/兽类）
│   ├── Env模块 - 环境监测站点
│   ├── Portal模块 - 门户网站内容管理
│   └── WebGIS模块 - 地图数据管理
├── Vue3管理后台 (端口 5175)
│   └── 数据管理、权限控制、内容发布
└── React门户网站 (端口 3000)
    └── 公众展示、物种浏览、新闻资讯
```

### 菜单ID分配规划

所有自定义模块的菜单ID分配如下，确保无冲突：

| 模块名称 | ID范围 | 预留空间 | 说明 |
|---------|--------|---------|------|
| **Bio模块** | 5000-5049 | 50个 | 物种名录、分类管理（植物/动物/真菌）、批量上传图片 |
| **WebGIS模块** | 5050-5099 | 50个 | 地图设置、图层管理、数据源管理、地图浏览 |
| **植物监测模块** | 5100-5149 | 50个 | 乔木/灌木/草本层监测 |
| **动物监测模块** | 5150-5199 | 50个 | 鸟类/兽类监测 |
| **环境监测模块** | 5200-5249 | 50个 | 监测站点管理 |
| **Portal门户模块** | 5250-5299 | 50个 | 新闻、轮播图、网站配置 |

**预留ID范围**：
- 5300-9999：预留给未来扩展（AI服务等新模块）

> ⚠️ **重要提示**：在添加新菜单时，请严格遵守ID分配规则，避免ID冲突！


### 一键部署
```bash
# 1. 进入项目目录
cd BiodiveristySystem

# 2. 执行数据库重置脚本（一键初始化所有模块）
chmod +x reset_database.sh
./reset_database.sh
# 输入 yes 确认
# 等待约1-2分钟完成数据库初始化

# 3. 编译并启动后端 (端口 48080)
mvn clean compile package -Dmaven.test.skip=true
# 等待约50秒编译完成
nohup java -jar yudao-server/target/yudao-server.jar --server.port=48080 > backend.log 2>&1 &
# 等待30-40秒后端完全启动

# 4. 安装并启动Vue3管理后台 (端口 5175)
cd yudao-ui/yudao-ui-admin-vue3
npm install --legacy-peer-deps  # 首次运行，约5-10分钟
npm run dev
# 等待前端编译完成，浏览器自动打开

# 5. (可选) 安装并启动React门户网站 (端口 3000)
# 在新终端窗口执行：
cd yudao-ui-portal-react
npm install --legacy-peer-deps  # 首次运行，约1-2分钟
npm run dev
```

### 访问系统
- **管理后台**: http://localhost:5175
  - 账号：`admin` / 密码：`admin123`
  - 功能：数据管理、物种录入、监测记录、权限配置
  
- **门户网站**: http://localhost:3000
  - 功能：物种展示、新闻浏览、保护区介绍
  - 支持多租户访问（通过域名识别）

### 部署包含的模块（reset_database.sh执行流程）

`reset_database.sh` 脚本会自动执行以下11个步骤：

1. **[1/11] 删除并重建数据库** - `ruoyi_vue_pro`
2. **[2/11] 导入基础系统表** - `sql/mysql/ruoyi-vue_pro.sql` (32张表)
3. **[3/11] 导入Quartz定时任务表** - `sql/mysql/quartz.sql` (11张表)
4. **[4/11] 导入Bio模块核心表结构** - `sql/bio/01_core_schema/*.sql` (15张表)
5. **[5/11] 导入Bio模块菜单配置** - `sql/bio/02_menu_config/*.sql` (29个菜单)
6. **[6/11] 导入WebGIS模块** - `sql/webgis/01_core_schema + 02_menu_config` (3张表, 20个菜单)
7. **[7/11] 导入植物监测模块** - `sql/plant_monitor/*.sql` (5张表, 22个菜单)
8. **[8/11] 导入动物监测模块** - `sql/animal_monitor/*.sql` (6张表, 15个菜单)
9. **[9/11] 导入环境监测模块** - `sql/hjjc/*.sql` (4张表, 7个菜单)
10. **[10/11] 导入Portal门户模块** - `sql/portal/01_core_schema + 02_menu_config` (3张表, 14个菜单)
11. **[11/11] 验证导入结果** - 统计表数量和模块完整性

**总计**：约90张表，107个菜单项

> ✅ **2025-12-17更新**：已移除错误的`fix_custom_modules_permissions.sql`脚本，WebGIS权限已在步骤6中正确配置

---

## 🔧 环境要求

### 必需软件
- **Java**: JDK 1.8+ (推荐 JDK 11)
- **Maven**: 3.6+
- **Node.js**: 16+ (推荐 18.x)
- **MySQL**: 5.7+ 或 8.0+
- **Git**: 最新版本

### 确认环境
```bash
java -version
mvn -version
node -version
npm -version
mysql --version
```

---

## 🗄️ 数据库初始化

### 1. 创建数据库
```bash
mysql -u root -p
```

```sql
CREATE DATABASE IF NOT EXISTS `ruoyi_vue_pro`
  DEFAULT CHARACTER SET utf8mb4 
  COLLATE utf8mb4_unicode_ci;

USE `ruoyi_vue_pro`;
```

### 2. 导入基础架构
```bash
# 2.1 核心系统架构（基础框架）
mysql -u root -p ruoyi_vue_pro < sql/mysql/ruoyi-vue-pro.sql

# 2.2 定时任务（可选）
mysql -u root -p ruoyi_vue_pro < sql/mysql/quartz.sql
```

### 3. 导入生物多样性模块

#### 选项A：空数据库（推荐新环境）
```bash
# 3.1 创建生物数据表结构
mysql -u root -p ruoyi_vue_pro < sql/bio/01_core_schema/01_bio_database_schema.sql

# 3.2 导入生物模块菜单
mysql -u root -p ruoyi_vue_pro < sql/bio/02_menu_config/00_bio_complete_menu_import.sql

# 3.3 导入示例数据（可选）
mysql -u root -p ruoyi_vue_pro < sql/bio/03_sample_data/03_sample_data.sql
```

#### 选项B：有现有数据（升级环境）
```bash
# 只导入菜单配置
mysql -u root -p ruoyi_vue_pro < sql/bio/02_menu_config/00_bio_complete_menu_import.sql
```

### 4. 导入WebGIS模块（可选）

```bash
# 4.1 创建WebGIS表结构
mysql -u root -p ruoyi_vue_pro < sql/webgis/01_core_schema/01_webgis_database_schema.sql

# 4.2 导入WebGIS菜单配置
mysql -u root -p ruoyi_vue_pro < sql/webgis/02_menu_config/00_webgis_complete_menu_import.sql

# 4.3 设置默认地图配置
mysql -u root -p ruoyi_vue_pro < sql/webgis/04_force_default_map_setting.sql
```

> **注意**: WebGIS模块已重构为规范化结构（01_core_schema + 02_menu_config），菜单权限映射已完全修正。

### 5. 导入植物监测模块

```bash
# 5.1 创建植物监测表结构（站点/样方/记录/物种）
mysql -u root -p ruoyi_vue_pro < sql/plant_monitor/01_core_schema/01_plant_monitor_database_schema.sql

# 5.2 导入植物监测菜单
# 5.2 导入植物监测菜单（权限已修正）
mysql -u root -p ruoyi_vue_pro < sql/plant_monitor/02_menu_config/00_plant_monitor_complete_menu_import.sql
```

> **注意**: 植物监测模块已重构。权限标识统一为 `plant:monitor-record:*`，与后端Controller一致。

#### 植物监测模块部署注意事项

- **表结构脚本位置**：
  - 站点/样方/记录/物种表结构：`sql/plant_monitor/01_core_schema/01_plant_monitor_database_schema.sql`
  - 菜单与权限：`sql/plant_monitor/02_menu_config/00_plant_monitor_complete_menu_import.sql`
- **关键字段说明**（新库使用上述脚本会自动创建）：
  - `plant_monitor_site.place_name`：地点名称，供列表查询与分组使用。
  - `plant_quadrat.area`：样方面积(平方米)，供统计与导出使用。
  - `plant_monitor_record.monitor_data` (JSON)：存放监测记录的扩展信息和物种观测数据，字段名为 `speciesData`。
- **老库升级场景（已存在 plant_monitor_* 表时）**：
  - 如遇到 `Unknown column 'place_name' in 'field list'` 错误，可执行：
    - `ALTER TABLE plant_monitor_site ADD COLUMN place_name varchar(100) DEFAULT NULL COMMENT '地点名称';`
  - 如遇到 `Unknown column 'area' in 'field list'` 错误，可执行：
    - `ALTER TABLE plant_quadrat ADD COLUMN area decimal(10,2) DEFAULT NULL COMMENT '样方面积(平方米)';`
  - 若列已存在，执行时提示重复列错误，可忽略该错误或手动跳过对应语句。
- **物种数据存储方式**：
  - 植物“名录”基础信息存放在 `bio_plants` 表（由 `sql/bio/01_core_schema/01_bio_database_schema.sql` 创建）。
  - 每条监测记录的“物种观测数据”落库在 `plant_monitor_record.monitor_data` JSON 字段中的 `speciesData` 数组，而不再写入三张 `plant_monitor_species_tree/shrub/herb` 明细表（这三张表主要用于兼容历史数据）。
- **建议的测试步骤**：
  1. 在 `bio_plants` 表插入几条测试植物数据（中文名+拉丁名）。
  2. 进入管理后台 → 植物监测 → 乔木/灌木/草本层，使用“添加物种”中的“选择植物”功能验证物种搜索。
  3. 新增一条监测记录并保存，确认主列表可正常刷新且无 404 / SQL 字段缺失错误。

### 6. 导入动物监测模块

```bash
# 6.1 创建兽类监测表结构
mysql -u root -p ruoyi_vue_pro < sql/animal_monitor/01_schema/01_mammal_monitor_schema.sql

# 6.2 创建鸟类监测表结构
mysql -u root -p ruoyi_vue_pro < sql/animal_monitor/01_schema/02_bird_monitor_schema.sql

# 6.3 导入动物监测菜单
mysql -u root -p ruoyi_vue_pro < sql/animal_monitor/02_menu/00_animal_monitor_menu_import.sql
```

**功能说明**：
- **兽类监测**：监测记录主表、物种明细表
- **鸟类监测**：观测事件、样点/样线/分区观测、鸟体测量、红外相机记录
- **后端模块**：`yudao-module-animal`
- **权限标识**：`animal:*`

### 7. 导入环境监测模块

```bash
# 7.1 创建环境监测站点表
mysql -u root -p ruoyi_vue_pro < sql/hjjc/01_environmental_monitoring_station.sql

# 7.2 导入环境监测菜单
mysql -u root -p ruoyi_vue_pro < sql/hjjc/02_environmental_monitoring_menu.sql
```

**功能说明**：
- **监测站点管理**：站点基本信息、地理位置、运行状态
- **菜单结构**：环境监测管理 → 监测站点
- **权限标识**：`env:station:*`

### 8. 导入Portal门户模块（推荐）

Portal模块提供公众展示网站的数据管理功能，包括网站配置、轮播图、新闻、物种展示等。

```bash
# 8.1 创建Portal核心表结构（包含网站配置、轮播图、新闻、首页统计卡片等）
mysql -u root -p ruoyi_vue_pro < sql/portal/01_core_schema/01_portal_database_schema.sql

# 8.2 导入Portal菜单配置
mysql -u root -p ruoyi_vue_pro < sql/portal/02_menu_config/01_portal_complete_menu_import.sql
```

**重要功能说明**：
- `portal_website_config` 表包含网站全局配置，核心字段包括：
  - **背景图配置**：
    - `reserve_info_background_image`: 首页保护区信息背景图URL
    - `about_page_hero_image`: 关于页面Hero背景图URL
  - **首页统计卡片配置**（4个卡片 x 5个字段 = 20个字段）：
    - `stat_card1_title/description/icon/icon_color/image`: 统计卡片1配置
    - `stat_card2_title/description/icon/icon_color/image`: 统计卡片2配置
    - `stat_card3_title/description/icon/icon_color/image`: 统计卡片3配置
    - `stat_card4_title/description/icon/icon_color/image`: 统计卡片4配置
  - **图标选择**：支持10种图标（leaf、trees、users、shield、bird、rabbit、bug、map-pin、calendar、sprout）
  - **配色方案**：提供8种预设配色，可在管理后台可视化选择

⚠️ **字段命名规则**：统计卡片字段使用 `stat_card1_*` 格式（数字后无下划线），这是为了匹配MyBatis的驼峰命名转换规则（statCard1Title → stat_card1_title）

💡 **管理后台配置**：登录后进入"网页管理 > 网站配置"，可在"首页横幅"下方找到"首页统计卡片"配置区域

### 9. 验证数据库
```bash
mysql -u root -p ruoyi_vue_pro -e "
SELECT 
  (SELECT COUNT(*) FROM system_menu WHERE name LIKE '%生物%' OR name LIKE '%植物%' OR name LIKE '%动物%' OR name LIKE '%真菌%') as bio_menus,
  (SELECT COUNT(*) FROM system_menu WHERE name LIKE '%植物监测%') as plant_monitor_menus,
  (SELECT COUNT(*) FROM system_menu WHERE name LIKE '%动物监测%' OR name LIKE '%鸟类%' OR name LIKE '%兽类%') as animal_monitor_menus,
  (SELECT COUNT(*) FROM system_menu WHERE name LIKE '%环境监测%') as env_monitor_menus,
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA='ruoyi_vue_pro' AND TABLE_NAME LIKE 'bio_%') as bio_tables,
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA='ruoyi_vue_pro' AND TABLE_NAME LIKE 'plant_monitor_%') as plant_tables,
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA='ruoyi_vue_pro' AND (TABLE_NAME LIKE 'bird_%' OR TABLE_NAME LIKE 'mammal_%' OR TABLE_NAME LIKE 'monitor_record_%')) as animal_tables,
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA='ruoyi_vue_pro' AND TABLE_NAME LIKE 'webgis_%') as webgis_tables;
"
```

**预期结果**：
- bio_menus: 应该 > 15（生物多样性模块菜单）
- plant_monitor_menus: 应该 > 5（植物监测菜单）
- animal_monitor_menus: 应该 > 5（动物监测菜单）
- env_monitor_menus: 应该 >= 2（环境监测菜单）
- bio_tables: 应该 >= 15（生物多样性表）
- plant_tables: 应该 >= 6（植物监测相关表：站点/样方/记录 + 3 张物种表）
- animal_tables: 应该 >= 6（动物监测表：鸟类+兽类）
- webgis_tables: 应该 >= 5（WebGIS表，含环境监测站点）

---

## 🚀 后端部署

### 1. 克隆代码（如果是全新环境）
```bash
cd ~/Desktop
git clone <your-repository-url> BiodiveristySystem
cd BiodiveristySystem
```

### 2. 配置数据库连接
编辑 `yudao-server/src/main/resources/application-local.yaml`:

```yaml
spring:
  datasource:
    dynamic:
      primary: master
      datasource:
        master:
          url: jdbc:mysql://127.0.0.1:3306/ruoyi_vue_pro?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&nullCatalogMeansCurrent=true
          username: root
          password: 123456  # 改成你的密码
```

### 3. 清理并编译打包
```bash
# 强制清理
mvn clean

# 编译和打包（跳过测试）
mvn compile package -Dmaven.test.skip=true
```

**预期时间**: 3-5分钟（首次构建更久）

### 4. 启动后端
```bash
# 停止旧进程（如果有）
pkill -9 -f "java.*yudao-server"

# 启动后端（端口48080）
nohup java -jar yudao-server/target/yudao-server.jar --server.port=48080 > ~/logs/yudao-server.log 2>&1 &

# 查看日志
tail -f ~/logs/yudao-server.log
```

### 5. 验证后端启动
```bash
# 等待30秒让服务启动
sleep 30

# 测试健康检查
curl http://localhost:48080/admin-api/system/auth/get-permission-info

# 测试登录
curl -X POST "http://localhost:48080/admin-api/system/auth/login" \
  -H "Content-Type: application/json" \
  -H "tenant-id: 1" \
  -d '{"username":"admin","password":"admin123"}'
```

**预期结果**: 返回JSON包含 `"code":0` 和 `"data":{"accessToken":"..."}`

---

## 🎨 前端部署

### 1. 进入前端目录
```bash
cd yudao-ui/yudao-ui-admin-vue3
```

### 2. 安装依赖

#### 方法一：标准安装（推荐）
```bash
npm install
```

#### 方法二：清理重装（遇到问题时）
```bash
# 删除旧依赖和缓存
rm -rf node_modules package-lock.json

# 重新安装（使用legacy模式解决依赖冲突）
npm install --legacy-peer-deps
```

**预期时间**: 5-10分钟（首次安装）

**常见问题**：
- 如遇到 `EBADPLATFORM` 错误，使用 `--legacy-peer-deps` 参数
- Mac系统可能需要清理npm缓存：`npm cache clean --force`
- 安装过程会有一些deprecation警告，可以忽略

### 3. 配置环境变量
检查 `.env.local` 文件：

```env
NODE_ENV=development
VITE_PORT=5175

# 后端地址
VITE_BASE_URL='http://localhost:48080'
VITE_API_URL=/admin-api

# 多租户
VITE_APP_TENANT_ENABLE=true
VITE_APP_DEFAULT_TENANT_ID=1
```

### 4. 启动Vue3管理后台
```bash
# 停止旧进程（如果有）
lsof -ti:5175 | xargs kill -9 2>/dev/null

# 启动前端开发服务器
npm run dev
```

**预期输出**:
```
VITE v5.x.x  ready in xxx ms

➜  Local:   http://localhost:5175/
➜  Network: http://192.168.x.x:5175/
```

### 5. 启动React门户网站（可选）

**目录**: `yudao-ui-portal-react`  
**端口**: 3000  
**用途**: 公众展示网站（物种展示、新闻发布等）

#### 安装依赖（首次运行必需）
```bash
# 进入React门户项目
cd ../../yudao-ui-portal-react

# 安装依赖（使用legacy模式）
npm install --legacy-peer-deps
```

**预期时间**: 1-2分钟

#### 启动开发服务器
```bash
# 停止旧进程（如果有）
lsof -ti:3000 | xargs kill -9 2>/dev/null

# 启动React前端
npm run dev
```

**预期输出**:
```
VITE v6.x.x  ready in xxx ms

➜  Local:   http://localhost:3000/
➜  Network: use --host to expose
```

**配置说明**:
- `vite.config.ts` 已自动配置API代理到后端 (端口 48080)
- 支持多租户域名识别
- 详细配置见 `API_INTEGRATION.md` 和 `多租户使用说明.md`

**功能特性**:
- 保护区首页展示
- 物种信息浏览（植物、动物、真菌）
- 新闻资讯发布
- 轮播图管理
- 响应式设计（支持移动端）

---

## ✅ 验证测试

### 0. 清除浏览器缓存（重要！）

⚠️ **数据库重置后首次访问前端时，必须清除浏览器缓存**，否则会因旧token导致登录问题或无限请求循环。

**方法**：
- Chrome/Edge: `Ctrl+Shift+Delete` (Windows) 或 `Cmd+Shift+Delete` (Mac)
- 或直接硬刷新: `Ctrl+Shift+R` (Windows) 或 `Cmd+Shift+R` (Mac)
- 或打开浏览器无痕模式访问

### 1. 登录系统
访问：http://localhost:5175

```
用户名: admin
密码: admin123
```

### 2. 检查菜单
登录后应该看到：
- ✅ 首页
- ✅ 多样性信息管理
  - ✅ 植物名录
  - ✅ 动物名录
  - ✅ 真菌名录
  - ✅ 分类信息管理
- ✅ 植物监测
  - ✅ 乔木层类型
  - ✅ 灌木层类型
  - ✅ 草本层类型

### 3. 测试植物名录
1. 点击 "多样性信息管理" → "植物名录"
2. 应该能看到植物列表（如果有数据）
3. 点击"新增"按钮，表单应正常弹出
4. 尝试搜索功能

### 4. 测试植物监测
1. 点击 "植物监测" → "草本层类型"
2. 应该能看到监测记录列表
3. 点击"新增监测记录"，表单应正常弹出

### 5. API测试脚本
```bash
# 获取登录Token
TOKEN=$(curl -s -X POST "http://localhost:48080/admin-api/system/auth/login" \
  -H "Content-Type: application/json" \
  -H "tenant-id: 1" \
  -d '{"username":"admin","password":"admin123"}' | \
  python3 -c "import sys, json; print(json.load(sys.stdin)['data']['accessToken'])")

echo "Token: $TOKEN"

# 测试植物名录API
curl -s "http://localhost:48080/admin-api/bio/plants/page?pageNo=1&pageSize=10" \
  -H "Authorization: Bearer $TOKEN" \
  -H "tenant-id: 1" | python3 -m json.tool | head -20

# 测试植物监测API（草本层）
curl -s "http://localhost:48080/admin-api/plant/monitor-record/page?type=3&pageNo=1&pageSize=5" \
  -H "Authorization: Bearer $TOKEN" \
  -H "tenant-id: 1" | python3 -m json.tool | head -20
```

---

## 🐛 常见问题

### Q1: 后端启动失败 - 数据库连接错误
**症状**: 日志显示 `Communications link failure`

**解决**:
```bash
# 检查MySQL是否运行
mysql -u root -p -e "SELECT 1"

# 检查数据库配置
cat yudao-server/src/main/resources/application-local.yaml | grep -A 5 "datasource"
```

### Q2: 前端页面空白或404
**症状**: 访问某些页面显示空白或Not Found

**解决**:
```bash
# 清除前端缓存
cd yudao-ui/yudao-ui-admin-vue3
rm -rf node_modules/.vite
npm run dev
```

### Q3: 植物监测模块500错误
**症状**: 访问植物监测页面显示"系统异常"或接口返回 500/SQL 字段不存在错误

**检查**:
```bash
# 1）检查植物监测相关表是否存在
mysql -u root -p ruoyi_vue_pro -e "SHOW TABLES LIKE 'plant_monitor_%'"

# 2）检查关键字段是否存在
mysql -u root -p ruoyi_vue_pro -e "SHOW COLUMNS FROM plant_monitor_site LIKE 'place_name'"
mysql -u root -p ruoyi_vue_pro -e "SHOW COLUMNS FROM plant_quadrat LIKE 'area'"
mysql -u root -p ruoyi_vue_pro -e "SHOW COLUMNS FROM plant_monitor_record LIKE 'monitor_data'"
```

**修复（新库或允许重建表时）**:
```bash
# 直接重新执行植物监测核心表结构脚本（会 DROP 并重建相关表，谨慎用于生产环境）
mysql -u root -p ruoyi_vue_pro < sql/plant_monitor/01_core_schema/01_plant_monitor_database_schema.sql
```

**修复（已有数据、只缺少列时）**:
```bash
# 仅补齐缺失的关键列（已存在则会报错，可忽略）
mysql -u root -p ruoyi_vue_pro -e "ALTER TABLE plant_monitor_site   ADD COLUMN place_name varchar(100) DEFAULT NULL COMMENT '地点名称';"
mysql -u root -p ruoyi_vue_pro -e "ALTER TABLE plant_quadrat       ADD COLUMN area decimal(10,2) DEFAULT NULL COMMENT '样方面积(平方米)';"
mysql -u root -p ruoyi_vue_pro -e "ALTER TABLE plant_monitor_record ADD COLUMN monitor_data json DEFAULT NULL COMMENT '监测数据JSON(包含基础信息和物种数据)';"
```

### Q4: 菜单没有显示
**症状**: 登录后某些模块菜单不显示

**解决**:
```bash
# 检查菜单数据
mysql -u root -p ruoyi_vue_pro -e "
SELECT id, name, status, visible 
FROM system_menu 
WHERE name LIKE '%植物%' OR name LIKE '%动物%' OR name LIKE '%真菌%'
LIMIT 20;
"

# 如果没有数据，重新导入菜单
mysql -u root -p ruoyi_vue_pro < sql/bio/02_menu_config/00_bio_complete_menu_import.sql
mysql -u root -p ruoyi_vue_pro < sql/plant_monitor/02_menu/add_plant_monitor_menu.sql
```

### Q5: 植物名录路由错误
**症状**: 控制台显示 "Unknown variable dynamic import"

**原因**: `routerHelper.ts` 的 plant 路径处理捕获了 bio 模块

**验证修复**:
```bash
# 检查routerHelper.ts第145行
grep -n "route.component?.startsWith('bio/')" yudao-ui/yudao-ui-admin-vue3/src/utils/routerHelper.ts

# 应该看到：
# 145:        } else if ((route.path.startsWith('plant') || route.path.includes('plant')) && !route.component?.startsWith('bio/')) {
```

### Q6: 多租户数据隔离问题
**症状**: 不同租户看到相同的物种数据

**检查配置**:
```bash
# 检查 application.yaml
grep -A 20 "ignore-tables" yudao-server/src/main/resources/application.yaml

# 应该包含：
# - bio_classification
# - bio_kingdom
# - bio_phylum
# - bio_class
# - bio_order
# - bio_family
# - bio_genus
```

### Q7: 植物搜索接口返回404 - Controller路径映射问题
**症状**: 前端调用 `/admin-api/plant/species/search` 返回404，但后端已启动且其他接口正常

**根本原因**: Controller的`@RequestMapping`注解错误地包含了`/admin-api`前缀

**错误示例**:
```java
@RestController
@RequestMapping("/admin-api/plant/species")  // ❌ 错误：包含 /admin-api
public class PlantSpeciesController {
    // 实际路径变成: /admin-api/admin-api/plant/species/search
}
```

**正确写法**:
```java
@RestController
// 注意：此处不包含 '/admin-api' 前缀，统一由 Spring Boot context-path 负责添加
@RequestMapping("/plant/species")  // ✅ 正确：只写模块路径
@Validated
public class PlantSpeciesController {
    // 实际路径: /admin-api/plant/species/search
}
```

**诊断步骤**:
```bash
# 1. 检查后端日志是否收到请求
grep "plant/species/search" ~/logs/yudao-server.log

# 2. 如果看到请求但跳转到 /error，检查Controller路径
grep -r "@RequestMapping.*admin-api.*plant" yudao-module-plant/

# 3. 移除 /admin-api 前缀后重新编译
mvn clean package -pl yudao-server -am -Dmaven.test.skip=true
```

**最佳实践**:
- ✅ Controller的`@RequestMapping`只写模块路径，如 `/plant/xxx`
- ✅ 统一的`/admin-api`前缀由配置管理  
- ❌ 避免在Controller中硬编码`/admin-api`

---

## 📝 提交代码

清理完成后，提交更改：

```bash
# 查看更改
git status

# 添加所有更改
git add .

# 提交
git commit -m "fix: 修复植物监测模块和多租户系统

主要修改：
1. 修复植物监测模块数据库表结构不匹配问题
   - 重建物种表(tree/shrub/herb)，字段完全匹配DO类
   - 注释Controller中旧表引用代码
   
2. 完善多租户系统
   - 移除前端硬编码tenant-id
   - 配置生物分类表为全局共享
   
3. 修复路由问题
   - routerHelper排除bio/路径避免冲突
   
4. 整理SQL文件
   - 创建 sql/plant_monitor/ 目录结构
   - 添加完整的部署文档

相关文件：
- sql/plant_monitor/ (新增)
- PlantMonitorRecordController.java (修改)
- application.yaml (修改)
- plant.ts, animal.ts, fungi.ts (修改)
- routerHelper.ts (修复)
- DEPLOYMENT_GUIDE.md (新增)"

# 推送到远程仓库
git push origin main
```

---

## 🎯 快速部署命令汇总

**完整全新部署**:
```bash
# 1. 数据库
mysql -u root -p ruoyi_vue_pro < sql/mysql/ruoyi-vue-pro.sql
mysql -u root -p ruoyi_vue_pro < sql/bio/01_core_schema/01_bio_database_schema.sql
mysql -u root -p ruoyi_vue_pro < sql/bio/02_menu_config/00_bio_complete_menu_import.sql
mysql -u root -p ruoyi_vue_pro < sql/plant_monitor/01_schema/create_plant_monitor_record.sql
mysql -u root -p ruoyi_vue_pro < sql/plant_monitor/01_schema/create_plant_monitor_site_and_quadrat.sql
mysql -u root -p ruoyi_vue_pro < sql/plant_monitor/01_schema/fix_species_tables_schema.sql
mysql -u root -p ruoyi_vue_pro < sql/plant_monitor/03_views/plant_monitor_complete.sql
mysql -u root -p ruoyi_vue_pro < sql/plant_monitor/04_indexes/plant_monitor_indexes_20251128.sql
mysql -u root -p ruoyi_vue_pro < sql/plant_monitor/02_menu/add_plant_monitor_menu.sql
mysql -u root -p ruoyi_vue_pro < sql/plant_monitor/05_permissions/plant_monitor_permissions.sql

# 动物监测模块
mysql -u root -p ruoyi_vue_pro < sql/animal_monitor/01_schema/01_mammal_monitor_schema.sql
mysql -u root -p ruoyi_vue_pro < sql/animal_monitor/01_schema/02_bird_monitor_schema.sql
mysql -u root -p ruoyi_vue_pro < sql/animal_monitor/02_menu/00_animal_monitor_menu_import.sql
# 可选：示例数据
mysql -u root -p ruoyi_vue_pro < sql/animal_monitor/03_sample_data/03_sample_data.sql

# 2. 后端
pkill -9 -f "java.*yudao-server"
mvn clean compile package -Dmaven.test.skip=true
nohup java -jar yudao-server/target/yudao-server.jar --server.port=48080 > ~/logs/yudao-server.log 2>&1 &

# 3. 前端
cd yudao-ui/yudao-ui-admin-vue3
rm -rf node_modules package-lock.json
npm install
npm run dev

# 4. 访问
# http://localhost:5175
# 用户名: admin / 密码: admin123
```

---

## 📷 批量上传图片功能

植物名录支持批量上传图片并自动匹配到物种。

### ZIP文件规范
```
plant-images.zip
  └── 物种中文名/           ← 必须与数据库中的物种名一致
      ├── 群落/
      ├── 全株/
      ├── 茎/
      ├── 根/
      ├── 叶/
      ├── 花/
      └── 果/
```

### 使用方法
1. 先导入植物名录数据（Excel）
2. 在植物管理页面点击"批量上传图片"
3. 选择按规范整理好的ZIP文件
4. 系统自动匹配物种并上传图片

### API接口
```
POST /admin-api/bio/species/plants/batch-upload-images
权限: bio:plants:batch-upload
```

详细方案文档: `docs/IMAGE_BATCH_UPLOAD_PROPOSAL.md`

---

## 📚 相关文档

- **项目文档**: https://doc.iocoder.cn/project-intro/
- **技术栈**: https://doc.iocoder.cn/technology/
- **数据库文档**: https://doc.iocoder.cn/db-doc/
- **多租户设计**: https://doc.iocoder.cn/saas-tenant/
- **生物模块**: `sql/bio/README.md`
- **植物监测**: `sql/plant_monitor/README.md`
- **批量上传图片**: `docs/IMAGE_BATCH_UPLOAD_PROPOSAL.md`

---

## 🆘 获取帮助

遇到问题？按照以下步骤：

1. **查看日志**:
   ```bash
   # 后端日志
   tail -100 ~/logs/yudao-server.log
   
   # 前端控制台
   浏览器按F12查看Console和Network
   ```

2. **运行验证脚本**: 参考 [验证测试](#验证测试) 章节

3. **检查配置**: 确认数据库连接、端口配置等

4. **参考文档**: 查看相关模块的README.md

5. **联系团队**: 提供完整的错误日志和复现步骤

---

**祝部署顺利！🎉**
