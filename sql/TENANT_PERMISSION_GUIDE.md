# 租户权限配置指南

## 📋 问题背景

在若依多租户系统中新增自定义模块（Bio、WebGIS、植物监测等）后，通过管理界面创建租户并分配权限时会失败。

## 🔍 问题根因

### 1. 权限标识不匹配
SQL导入的菜单配置中的 `permission` 字段与后端Controller的 `@PreAuthorize` 注解要求不一致：

| 模块 | SQL配置 | 后端要求 | 状态 |
|------|---------|----------|------|
| 植物监测-乔木层 | `plant:monitor:tree:query` | `plant:monitor-record:query` | ❌ 不匹配 |
| 植物监测-灌木层 | `plant:monitor:shrub:query` | `plant:monitor-record:query` | ❌ 不匹配 |
| 植物监测-草本层 | `plant:monitor:herb:query` | `plant:monitor-record:query` | ❌ 不匹配 |
| WebGIS-图层管理 | `webgis:layer:list` | `webgis:layer:query/create/...` | ⚠️ 缺少按钮 |
| WebGIS-数据源 | `webgis:datasource:list` | `webgis:datasource:query/create/...` | ⚠️ 缺少按钮 |

### 2. 菜单权限不完整
导入的SQL只创建了列表页面菜单，缺少操作按钮权限（查询、新增、修改、删除、导出等）。

## ✅ 生产环境解决方案

### 方案一：预防性修复（推荐）

在**首次部署**或**升级部署**时执行：

```bash
# 1. 修复权限标识
mysql -u root -p123456 ruoyi-vue-pro < sql/fix_custom_modules_permissions.sql

# 2. 验证配置
mysql -u root -p123456 ruoyi-vue-pro < sql/verify_tenant_permissions.sql

# 3. 清除缓存
redis-cli FLUSHALL

# 4. 重启后端
cd yudao-server
mvn clean package -DskipTests
nohup java -jar target/yudao-server.jar --spring.profiles.active=local > backend.log 2>&1 &
```

### 方案二：修复现有租户权限

如果租户已经创建，使用同步脚本：

```bash
# 修改 sync_tenant_permissions.sql 中的 @package_id
# 执行同步
mysql -u root -p123456 ruoyi-vue-pro < sql/sync_tenant_permissions.sql

# 清除缓存
redis-cli FLUSHALL

# 租户用户需要重新登录
```

## 📝 新模块接入检查清单

开发新模块时，必须确保以下内容一致：

### 1. 菜单SQL配置
```sql
-- 示例：正确的菜单配置
INSERT INTO system_menu (name, permission, type, sort, parent_id, ...) 
VALUES 
  ('模块名称', 'module:resource:list', 2, 1, 0, ...),        -- 列表页
  ('查询', 'module:resource:query', 3, 1, [parent_id], ...),  -- 查询按钮
  ('新增', 'module:resource:create', 3, 2, [parent_id], ...), -- 新增按钮
  ('修改', 'module:resource:update', 3, 3, [parent_id], ...), -- 修改按钮
  ('删除', 'module:resource:delete', 3, 4, [parent_id], ...), -- 删除按钮
  ('导出', 'module:resource:export', 3, 5, [parent_id], ...); -- 导出按钮
```

### 2. 后端Controller注解
```java
@RestController
@RequestMapping("/module/resource")
public class ResourceController {
    
    @GetMapping("/page")
    @PreAuthorize("@ss.hasPermission('module:resource:query')")  // 与菜单一致
    public CommonResult<PageResult<ResourceRespVO>> getPage(...) {
        // ...
    }
    
    @PostMapping("/create")
    @PreAuthorize("@ss.hasPermission('module:resource:create')") // 与菜单一致
    public CommonResult<Long> create(...) {
        // ...
    }
    
    // ... 其他方法
}
```

### 3. 前端路由配置
```typescript
// src/router/modules/module.ts
{
  path: '/module/resource',
  component: Layout,
  meta: { title: '模块名称' },
  children: [
    {
      path: 'index',
      component: () => import('@/views/module/resource/index.vue'),
      name: 'ModuleResource',
      meta: {
        title: '资源管理',
        icon: 'ep:menu',
        // 不设置permissions，由后端控制
      }
    }
  ]
}
```

## 🔧 部署后验证步骤

### 1. 检查权限标识
```sql
-- 检查自定义模块的权限配置
SELECT id, name, permission, type 
FROM system_menu 
WHERE id >= 5000  -- 自定义模块起始ID
ORDER BY id;
```

### 2. 检查租户套餐
```sql
-- 查看租户套餐包含的菜单
SELECT 
    tp.id,
    tp.name,
    COUNT(*) as menu_count
FROM system_tenant_package tp
CROSS JOIN (
    SELECT SUBSTRING_INDEX(SUBSTRING_INDEX(tp2.menu_ids, ',', n), ',', -1) as menu_id
    FROM system_tenant_package tp2
    CROSS JOIN (SELECT 1 n UNION SELECT 2 UNION SELECT 3 UNION ... UNION SELECT 100) nums
    WHERE CHAR_LENGTH(tp2.menu_ids) - CHAR_LENGTH(REPLACE(tp2.menu_ids, ',', '')) >= n - 1
) extracted_menus
WHERE menu_id BETWEEN 5000 AND 6000
GROUP BY tp.id, tp.name;
```

### 3. 测试租户权限
1. 创建测试租户
2. 使用租户管理员账号登录
3. 逐个测试自定义模块的访问和操作权限
4. 检查浏览器控制台和后端日志的权限错误

## 🚨 常见错误

### 错误1：403 Access Denied
```
原因：权限标识不匹配
解决：执行 fix_custom_modules_permissions.sql
```

### 错误2：菜单可见但无法操作
```
原因：缺少按钮权限
解决：导入完整的菜单SQL（包含type=3的按钮菜单）
```

### 错误3：新租户看不到自定义模块
```
原因：租户套餐未包含新菜单
解决：执行 sync_tenant_permissions.sql 或手动更新套餐
```

## 📚 相关文件

- `fix_custom_modules_permissions.sql` - 修复权限标识
- `verify_tenant_permissions.sql` - 验证权限配置
- `sync_tenant_permissions.sql` - 同步租户权限
- `webgis/fix_webgis_permissions.sql` - WebGIS按钮权限补丁

## 🔄 升级流程

当新增或修改自定义模块时：

1. **开发阶段**：确保SQL、后端、前端权限标识一致
2. **测试阶段**：使用verify脚本检查配置
3. **部署阶段**：先执行fix脚本，再重启服务
4. **验证阶段**：创建测试租户，全面测试功能
5. **生产阶段**：为现有租户执行sync脚本

## 💡 最佳实践

1. **统一权限命名规范**：`模块:资源:操作`（如 `bio:species:query`）
2. **完整的按钮权限**：每个列表页必须配套query/create/update/delete/export按钮
3. **权限验证脚本化**：每次部署后自动运行验证脚本
4. **保持一致性**：SQL、后端、前端三处权限标识必须一致
5. **版本控制**：权限修复脚本纳入版本管理，记录每次变更

---

**维护人员**: 系统管理员  
**更新日期**: 2025-12-09  
**版本**: v1.0
