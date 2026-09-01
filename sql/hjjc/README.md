# 环境监测站点模块 SQL 脚本

## 📁 文件说明

### 数据表脚本
- **`01_environmental_monitoring_station.sql`** - 环境监测站点数据表创建和测试数据

### 菜单配置脚本  
- **`02_environmental_monitoring_menu.sql`** - 环境监测站点菜单和权限配置

## 🚀 使用方法

### 方法一：命令行执行（推荐）

```bash
# 1. 执行数据表创建脚本
mysql -u root -p123456 -D "ruoyi-vue-pro" --default-character-set=utf8mb4 -e "source d:/11433/Documents/lxr-monitor/BiodiveristySystem/sql/env/01_environmental_monitoring_station.sql"

# 2. 执行菜单配置脚本
mysql -u root -p123456 -D "ruoyi-vue-pro" --default-character-set=utf8mb4 -e "source d:/11433/Documents/lxr-monitor/BiodiveristySystem/sql/env/02_environmental_monitoring_menu.sql"
```

### 方法二：MySQL客户端执行

```sql
-- 连接到数据库
USE ruoyi-vue-pro;

-- 执行脚本
source d:/11433/Documents/lxr-monitor/BiodiveristySystem/sql/env/01_environmental_monitoring_station.sql;
source d:/11433/Documents/lxr-monitor/BiodiveristySystem/sql/env/02_environmental_monitoring_menu.sql;
```

## 📊 创建的内容

### 数据表
- **`webgis_environmental_monitoring_station`** - 环境监测站点主表
  - 包含站点基本信息、地理位置、状态等字段
  - 预置3条测试数据（北京、上海、广州监测站）

### 菜单结构
```
环境监测管理 (一级菜单)
└── 监测站点 (二级菜单)
    ├── 站点查询 (权限)
    ├── 站点新增 (权限)
    ├── 站点修改 (权限)
    ├── 站点删除 (权限)
    └── 站点导出 (权限)
```

### 权限配置
- 所有菜单和权限已分配给超级管理员角色 (role_id = 1)

## ✅ 验证方法

### 验证数据表
```sql
-- 检查表是否创建成功
SHOW TABLES LIKE 'webgis_environmental_monitoring_station';

-- 检查测试数据
SELECT COUNT(*) FROM webgis_environmental_monitoring_station;
```

### 验证菜单配置
```sql
-- 检查菜单是否创建成功
SELECT id, name, parent_id, path, component 
FROM system_menu 
WHERE name LIKE '%环境监测%' OR name LIKE '%监测站点%' 
ORDER BY id;

-- 检查权限分配
SELECT COUNT(*) as assigned_permissions
FROM system_role_menu srm
JOIN system_menu sm ON srm.menu_id = sm.id
WHERE srm.role_id = 1 
AND sm.name IN ('环境监测管理', '监测站点', '站点查询', '站点新增', '站点修改', '站点删除', '站点导出');
```

## 🔧 注意事项

1. **执行顺序** - 必须先执行数据表脚本，再执行菜单配置脚本
2. **字符编码** - 使用 `--default-character-set=utf8mb4` 确保中文正确显示
3. **权限要求** - 需要有数据库的 CREATE、INSERT 权限
4. **重复执行** - 脚本使用了 `ON DUPLICATE KEY UPDATE`，可以安全地重复执行

## 📋 相关文件

### 后端代码
- **模块位置**: `yudao-module-env/`
- **API路径**: `/env/station/*`
- **权限标识**: `env:station:*`

### 前端代码
- **页面组件**: `src/views/env/station/index.vue`
- **API接口**: `src/api/env/station.ts`
- **菜单路径**: 环境监测管理 → 监测站点
