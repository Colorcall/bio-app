# 植物监测模块SQL文件说明

## 目录结构

```
sql/plant_monitor/
├── 01_core_schema/              # 核心表结构
│   └── 01_plant_monitor_database_schema.sql    # 包含站点、样方、记录、物种等6张表
├── 02_menu_config/              # 菜单配置
│   └── 00_plant_monitor_complete_menu_import.sql  # 包含乔木/灌木/草本的菜单和权限
└── README.md                    # 说明文档
```

## 权限说明

后端Controller统一使用了 `plant:monitor-record:*` 权限标识，因此菜单配置已修正如下：

| 菜单名称 | ID | 权限标识 |
|---------|----|---------|
| **乔木层监测** | 5075 | `plant:monitor-record:query` |
| 乔木-查询 | 5076 | `plant:monitor-record:query` |
| 乔木-新增 | 5077 | `plant:monitor-record:create` |
| 乔木-修改 | 5078 | `plant:monitor-record:update` |
| 乔木-删除 | 5079 | `plant:monitor-record:delete` |
| 乔木-导出 | 5080 | `plant:monitor-record:export` |
| 乔木-导入 | 5081 | `plant:monitor-record:import` |

*灌木层(5082)和草本层(5089)的权限配置与乔木层完全一致。*

## 历史文件处理

以下旧目录/文件可删除：
- `01_schema/`
- `02_menu/`
- `02_permissions/`
- `03_views/`
- `04_indexes/`
