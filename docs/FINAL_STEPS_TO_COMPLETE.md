# 气象模块迁移 - 最后步骤

## 当前状态

✅ **已完成的工作**：
1. 独立气象模块已启用并运行正常
2. sw模块中的气象代码已完全删除
3. 前端旧文件已清理
4. 数据库菜单配置已更新
5. 后端服务运行正常（http://localhost:48080）

⏳ **待完成**：
- 执行数据同步填充新表 `meteorology_record`
- 验证四合站数据显示

## 问题说明

前端显示空白是正常的，因为新表 `meteorology_record` 目前是空的，需要从外部API同步数据。

## 立即执行的步骤

### 方式1：通过Swagger UI（推荐）

1. **获取新Token**
   - 在前端登录系统
   - 按F12打开开发者工具 → Network标签
   - 刷新页面，找到任意请求
   - 复制请求头中的 `Authorization: Bearer xxx` 值

2. **访问Swagger UI**
   - 打开：http://localhost:48080/swagger-ui/index.html
   - 点击右上角 **"Authorize"** 按钮
   - 输入Token（完整的 `Bearer xxx` 或只输入Token值）
   - 点击 **"Authorize"** 确认

3. **执行同步接口**
   - 找到：**管理后台 - 气象监测记录**
   - 定位：**POST /meteorology/sync** - "同步气象数据从外部API"
   - 点击 **"Try it out"**
   - 填入参数：
     - startTime: `2025-04-01 00:00:00`
     - endTime: `2026-01-31 23:59:59`
   - 点击 **"Execute"**

4. **查看结果**
   - 成功：`{"code":0,"data":数字,"msg":""}`
   - 数字表示同步的记录数
   - 如果是0，检查后端日志查看外部API错误

5. **验证前端**
   - 硬刷新浏览器：`Ctrl + Shift + R`
   - 访问"四合监测站"页面
   - 检查"风向(°)"和"空气温度(℃)"是否显示数值

### 方式2：通过PowerShell命令行

如果Swagger UI不方便，可以使用命令行：

```powershell
# 1. 从前端获取新Token（替换下面的 YOUR_NEW_TOKEN）
$token = "YOUR_NEW_TOKEN"

# 2. 执行同步
$response = Invoke-WebRequest -Method POST `
  -Uri "http://localhost:48080/admin-api/meteorology/sync?startTime=2025-04-01%2000:00:00&endTime=2026-01-31%2023:59:59" `
  -Headers @{"Authorization"="Bearer $token"; "tenant-id"="1"} `
  -TimeoutSec 300

# 3. 查看结果
Write-Host "Status: $($response.StatusCode)"
Write-Host "Content: $($response.Content)"
```

## 如果同步返回0条记录

外部API可能有问题，原因可能是：
1. 外部API授权Token过期或无效
2. 外部API服务不可用
3. 配置的设备ID不正确

**解决方案**：
- 检查后端日志中的详细错误信息
- 或通过前端的"导入"功能手动导入历史数据

## 验证清单

完成同步后，请验证：
- [ ] 同步接口返回成功（code=0）
- [ ] 返回的记录数大于0
- [ ] 前端"抓吉监测站"页面显示数据
- [ ] 前端"四合监测站"页面显示数据
- [ ] "风向(°)"列显示数值
- [ ] "空气温度(℃)"列显示数值

## 新架构说明

| 功能 | 新端点 | 数据表 |
|------|--------|--------|
| 分页查询 | GET /admin-api/meteorology/page | meteorology_record |
| 数据同步 | POST /admin-api/meteorology/sync | meteorology_record |
| 创建记录 | POST /admin-api/meteorology/{station}/create | meteorology_record |

## 旧表清理（可选）

确认新系统运行正常后，可以删除旧表：
```sql
DROP TABLE IF EXISTS `qx_meteorology_record`;
```

## 技术支持

如遇问题，请提供：
1. Swagger UI的响应结果截图
2. 后端日志中的错误信息
3. 前端浏览器控制台的错误信息
