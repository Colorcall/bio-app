# 动物监测模块 SQL 文件说明

## 概述
本目录用于 **动物监测模块（兽类监测 + 鸟类监测）** 的数据库初始化，风格与 `sql/bio` 目录保持一致，方便新开发者一键初始化开发环境。

> ⚠️ 重要说明：
> - 仅用于 **新开发环境或本地测试环境** 初始化
> - 不建议直接在已有生产环境上执行（可能会覆盖/删除数据）
> - 执行前请务必备份数据库

## 📁 目录结构

```text
sql/
  animal_monitor/
    README.md
    01_schema/
      01_animal_monitor_schema.sql     # 动物监测核心表结构（鸟类 + 兽类）
    02_menu/
      00_animal_monitor_menu_import.sql # 动物监测模块菜单与权限
```

## 1️⃣ 表结构初始化（01_schema）

- `01_schema/01_animal_monitor_schema.sql`
  - 基于当前项目中 `sql/mysql/bird_mammal_core_tables_only.sql` 整理而成
  - 包含以下核心表结构：
    - `monitor_record_main`                      兽类监测记录主表
    - `mammal_monitor_record_species`           兽类监测记录-物种明细
    - `bird_observation_event`                  鸟类观测事件主表
    - `bird_survey_detail`                      鸟类样点/样线/分区观测细节
    - `bird_measurement`                        鸟体测量数据
    - `bird_camera_trap_record`                 鸟类红外相机记录

**执行示例：**

```bash
mysql -u root -p ruoyi_vue_pro < sql/animal_monitor/01_schema/01_animal_monitor_schema.sql
```

## 2️⃣ 菜单与权限（02_menu）

- `02_menu/00_animal_monitor_menu_import.sql`
  - 基于 `yudao-module-animal/yudao-module-animal-biz/src/main/resources/sql/animal.sql` 抽取
  - 创建以下菜单：
    - 顶级菜单：`动物监测`（父菜单）
    - 子菜单：`鸟类监测` + 按钮权限（查询/创建/更新/删除/导出）
    - 子菜单：`兽类监测` + 按钮权限（查询/创建/更新/删除/导出）
  - 可选：为超级管理员（role_id = 1）分配动物监测菜单权限（脚本中提供示例语句）

**执行示例：**

```bash
mysql -u root -p ruoyi_vue_pro < sql/animal_monitor/02_menu/00_animal_monitor_menu_import.sql
```

## 3️⃣ 推荐初始化顺序

在全新环境中，推荐按照如下顺序执行（与 `DEPLOYMENT_GUIDE.md` 保持一致）：

```bash
# 1. 核心框架（Ruoyi）
mysql -u root -p ruoyi_vue_pro < sql/mysql/ruoyi-vue-pro.sql

# 2. 生物多样性核心（bio 模块）
mysql -u root -p ruoyi_vue_pro < sql/bio/01_core_schema/01_bio_database_schema.sql
mysql -u root -p ruoyi_vue_pro < sql/bio/02_menu_config/00_bio_complete_menu_import.sql

# 3. 植物监测模块
mysql -u root -p ruoyi_vue_pro < sql/plant_monitor/01_schema/create_plant_monitor_record.sql
mysql -u root -p ruoyi_vue_pro < sql/plant_monitor/01_schema/create_plant_monitor_site_and_quadrat.sql
mysql -u root -p ruoyi_vue_pro < sql/plant_monitor/01_schema/fix_species_tables_schema.sql
mysql -u root -p ruoyi_vue_pro < sql/plant_monitor/02_menu/add_plant_monitor_menu.sql

# 4. 动物监测模块（本目录）
mysql -u root -p ruoyi_vue_pro < sql/animal_monitor/01_schema/01_animal_monitor_schema.sql
mysql -u root -p ruoyi_vue_pro < sql/animal_monitor/02_menu/00_animal_monitor_menu_import.sql
```

执行完成后，重新启动后端服务并登录系统，即可在左侧菜单中看到：

- 「动物监测」
  - 「鸟类监测管理」
  - 「兽类监测管理」
