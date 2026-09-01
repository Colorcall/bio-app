# 生物多样性系统 SQL 文件说明

## 概述
本目录包含生物多样性系统的核心SQL文件，用于**新开发者初始化开发环境**。这些文件基于生产环境实际表结构生成，确保完全一致的数据库架构。

## ⚠️ 重要说明
- **这些SQL文件仅用于新开发者创建全新的开发环境**
- **不适用于已有数据的生产环境**
- **执行前请务必备份数据库**

## 📁 文件列表

### 01_core_schema - 核心架构
- `01_bio_database_schema.sql` - **必需** 完整的生物多样性数据库架构

### 02_menu_config - 菜单配置  
- `00_bio_complete_menu_import.sql` - **推荐** 完整Bio模块菜单和权限导入（包含植物、动物、真菌）
- `01_bio_plants_menu.sql` - 植物管理菜单配置
- `02_bio_animals_menu.sql` - 动物管理菜单配置
- `03_bio_classification_menu.sql` - 分类信息管理菜单配置  
- `04_bio_fungi_menu.sql` - 真菌管理菜单配置

### 03_sample_data - 示例数据
- `03_sample_data.sql` - **可选** 示例数据，包含基础分类和代表性物种

## 🚀 新开发者部署选项

### 选项1: 空数据库（推荐）
```bash
# 1. 创建表结构
mysql -u root -p your_database < sql/bio/01_core_schema/01_bio_database_schema.sql

# 2. 导入菜单
mysql -u root -p your_database < sql/bio/02_menu_config/00_bio_complete_menu_import.sql
```
**结果**: 完整的表结构 + 菜单配置（植物、动物、真菌），业务表为空

### 选项2: 包含示例数据
```bash
# 1-2. 执行选项1的步骤

# 3. 导入示例数据
mysql -u root -p your_database < sql/bio/03_sample_data/03_sample_data.sql
```
**结果**: 完整环境 + 基础分类框架 + 几条示例植物和动物数据

## 📊 表结构说明

#### 核心分类系统
- `bio_classification` - 现代树形分类结构（实际使用）
- `bio_kingdom/phylum/class/order/family/genus` - 传统分类层次（兼容保留）

#### 物种数据表
- `bio_plants` - 植物物种数据
- `bio_animals` - 动物物种数据  
- `bio_fungi` - 真菌物种数据

#### 地理分布表
- `bio_plant_distribution` - 植物分布记录
- `bio_animal_distribution` - 动物分布记录
- `bio_fungi_distribution` - 真菌分布记录

#### 媒体资源表
- `bio_images` - 生物图片管理
- `bio_videos` - 生物视频管理

## 技术特性

- **多租户架构**: 默认租户ID为1
- **外键约束**: 物种表通过genus_id关联到bio_classification表
- **审计字段**: 包含创建时间、更新时间、创建者等信息
- **逻辑删除**: 使用deleted字段实现软删除
- **完全兼容**: 与生产环境表结构100%一致