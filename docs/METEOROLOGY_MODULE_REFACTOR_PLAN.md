# 气象监测模块独立重构方案

## 目标
将气象数据从 `sw` 和 `shuizhi` 模块中独立出来，创建专门的 `yudao-module-meteorology` 模块。

## 当前状况
- **前端**：使用 `sw` 模块的接口 (`/sw/meteorology/*`)
- **数据同步**：使用 `shuizhi` 模块的外部API同步功能
- **数据库表**：`qx_meteorology_record`
- **权限标识**：`sw:meteorology:*`

## 重构计划

### 第一阶段：创建独立气象模块结构
1. 创建 `yudao-module-meteorology` 目录结构
2. 设置模块的 `pom.xml` 配置
3. 创建基础包结构

### 第二阶段：迁移后端代码
1. **Controller层**：从 `sw` 模块迁移 `MeteorologyRecordController`
2. **Service层**：迁移 `MeteorologyRecordService` 和实现类
3. **DAO层**：迁移 `MeteorologyRecordDO` 和 `MeteorologyRecordMapper`
4. **VO层**：迁移所有气象相关的VO类
5. **Convert层**：迁移转换器类
6. **数据同步**：从 `shuizhi` 模块迁移气象数据同步逻辑

### 第三阶段：更新API路径和权限
1. **API路径**：从 `/sw/meteorology/*` 改为 `/meteorology/*`
2. **权限标识**：从 `sw:meteorology:*` 改为 `meteorology:*`
3. **菜单配置**：更新系统菜单和权限配置

### 第四阶段：更新前端代码
1. **API调用**：更新 `/src/api/sw/meteorology.ts` 为 `/src/api/meteorology.ts`
2. **页面路径**：从 `/src/views/sw/meteorology/` 迁移到 `/src/views/meteorology/`
3. **路由配置**：更新前端路由配置
4. **权限检查**：更新页面中的权限检查标识

### 第五阶段：数据库和配置更新
1. **表名**：保持 `qx_meteorology_record` 不变（避免数据迁移）
2. **环境变量**：更新气象相关的环境变量配置
3. **同步配置**：统一气象数据同步配置

### 第六阶段：清理旧代码
1. 从 `sw` 模块删除气象相关代码
2. 从 `shuizhi` 模块删除气象相关代码
3. 更新模块依赖关系

## 详细实施步骤

### 1. 创建模块结构
```
yudao-module-meteorology/
├── yudao-module-meteorology-api/
│   └── src/main/java/cn/iocoder/yudao/module/meteorology/
├── yudao-module-meteorology-biz/
│   └── src/main/java/cn/iocoder/yudao/module/meteorology/
│       ├── controller/admin/
│       ├── service/
│       ├── dal/
│       │   ├── dataobject/
│       │   └── mysql/
│       ├── convert/
│       └── enums/
└── pom.xml
```

### 2. 新的API路径设计
- **基础路径**：`/admin-api/meteorology/`
- **页面查询**：`GET /meteorology/page`
- **数据同步**：`POST /meteorology/sync`
- **导入导出**：`POST /meteorology/import`, `GET /meteorology/export`

### 3. 权限重新设计
- **模块权限**：`meteorology:*`
- **具体权限**：
  - `meteorology:read` - 查看气象数据
  - `meteorology:create` - 创建气象记录
  - `meteorology:update` - 更新气象记录
  - `meteorology:delete` - 删除气象记录
  - `meteorology:import` - 导入气象数据
  - `meteorology:export` - 导出气象数据
  - `meteorology:sync` - 同步外部气象数据

### 4. 前端重构
- **新路径**：`/meteorology/index`
- **新API文件**：`/src/api/meteorology.ts`
- **新页面路径**：`/src/views/meteorology/`

## 优势
1. **模块职责清晰**：气象数据独立管理
2. **维护性提升**：气象功能集中在一个模块
3. **扩展性增强**：便于添加新的气象监测功能
4. **架构一致性**：与水质、水文模块保持一致的独立性

## 风险评估
1. **数据一致性**：迁移过程中需确保数据不丢失
2. **权限兼容性**：需要更新现有用户的权限配置
3. **前端兼容性**：需要同步更新前端路由和API调用
4. **部署影响**：需要重新编译和部署整个应用

## 实施建议
1. **分步实施**：按阶段逐步迁移，确保每个阶段都能正常运行
2. **备份数据**：在开始重构前备份相关数据和配置
3. **测试验证**：每个阶段完成后进行充分测试
4. **文档更新**：同步更新相关技术文档和用户手册
