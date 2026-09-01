# 外部数据同步功能使用指南

## 概述

本功能用于将外部水质监测网站 (http://sjgjzrbhq.meotter.net/#/home_stjc) 的数据同步到生物多样性监测系统中，支持水质监测和水文监测数据的自动同步。

## 功能特性

- ✅ 支持水质监测数据同步（15个监测指标）
- ✅ 支持水文监测数据同步（5个监测指标）
- ✅ 支持手动同步和自动定时同步
- ✅ 支持增量同步和完整同步
- ✅ 支持字段映射配置
- ✅ 支持数据去重和更新
- ✅ 提供连接测试功能

## 配置说明

### 1. 数据库连接配置

在 `application-local.yaml` 中配置外部数据源：

```yaml
spring:
  datasource:
    dynamic:
      datasource:
        external-water-quality:
          lazy: true
          url: jdbc:mysql://sjgjzrbhq.meotter.net:3306/water_monitoring?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&rewriteBatchedStatements=true&nullCatalogMeansCurrent=true
          username: ${EXTERNAL_DB_USERNAME:monitor_user}
          password: ${EXTERNAL_DB_PASSWORD:monitor_pass}
          driver-class-name: com.mysql.cj.jdbc.Driver
```

### 2. 同步配置

```yaml
external:
  monitor:
    sync:
      enabled: true          # 启用数据同步
      interval: 30          # 同步间隔（分钟）
      batch-size: 100       # 批量同步大小
    water-quality:
      table-name: water_quality_data  # 外部水质数据表名
    hydrology:
      table-name: hydrology_data      # 外部水文数据表名
```

### 3. 环境变量配置

设置以下环境变量：

```bash
# 外部数据库连接信息
EXTERNAL_DB_USERNAME=your_username
EXTERNAL_DB_PASSWORD=your_password

# 同步配置
EXTERNAL_SYNC_ENABLED=true
EXTERNAL_SYNC_INTERVAL=30
EXTERNAL_SYNC_BATCH_SIZE=100

# 表名配置
EXTERNAL_WATER_QUALITY_TABLE=water_quality_data
EXTERNAL_HYDROLOGY_TABLE=hydrology_data
```

## 数据映射

### 水质监测数据映射

| 本地字段 | 外部字段 | 说明 |
|---------|---------|------|
| record_date | monitoring_time | 监测时间 |
| battery_voltage_v | battery_voltage | 电池电压(V) |
| total_dissolved_solids_gl | tds | 总溶解固体(g/L) |
| cod_mg_l | cod | COD(mg/L) |
| water_temperature_c | temperature | 水温(℃) |
| dissolved_oxygen_mg_l | dissolved_oxygen | 溶解氧(mg/L) |
| turbidity_ntu | turbidity | 浊度(NTU) |
| conductivity_ms_cm | conductivity | 电导率(mS/cm) |
| chlorophyll_ug_l | chlorophyll | 叶绿素(μg/L) |
| cyanobacteria_ug_l | cyanobacteria | 蓝绿藻(μg/L) |
| ph | ph_value | PH值 |
| ammonium_ion_mg_l | ammonium | 铵离子(mg/L) |
| ammonia_nitrogen_mg_l | ammonia_nitrogen | 氨氮(mg/L) |
| salinity_ppt | salinity | 盐度(ppt) |
| suspended_solids_mg_l | suspended_solids | 悬浮物(mg/L) |
| transparency_cm | transparency | 透明度(cm) |

### 水文监测数据映射

| 本地字段 | 外部字段 | 说明 |
|---------|---------|------|
| record_date | monitoring_time | 监测时间 |
| battery_voltage_v | battery_voltage | 电池电压(V) |
| cumulative_flow_m3 | cumulative_flow | 累计流量(m³) |
| average_velocity_ms | avg_velocity | 平均流速(m/s) |
| average_flow_m3s | avg_flow | 平均流量(m³/s) |
| water_depth_m | water_depth | 水深(m) |

## API接口

### 1. 手动同步接口

#### 同步水质数据
```http
POST /admin-api/shuizhi/external-sync/water-quality
Content-Type: application/x-www-form-urlencoded

startTime=2026-01-01 00:00:00&endTime=2026-01-18 23:59:59
```

#### 同步水文数据
```http
POST /admin-api/shuizhi/external-sync/hydrology
Content-Type: application/x-www-form-urlencoded

startTime=2026-01-01 00:00:00&endTime=2026-01-18 23:59:59
```

#### 完整同步
```http
POST /admin-api/shuizhi/external-sync/full-sync
```

#### 增量同步
```http
POST /admin-api/shuizhi/external-sync/incremental-sync
```

#### 测试连接
```http
GET /admin-api/shuizhi/external-sync/test-connection
```

### 2. 响应格式

```json
{
  "code": 0,
  "data": "同步完成 - 水质数据: 150 条, 水文数据: 120 条",
  "msg": "操作成功"
}
```

## 定时任务配置

系统提供了定时任务来自动同步数据：

### 1. 创建定时任务

在系统管理 -> 定时任务中创建新任务：

- **任务名称**: 外部数据同步
- **任务组名**: DEFAULT
- **调用目标字符串**: `externalDataSyncJob.execute('incremental')`
- **cron表达式**: `0 */30 * * * ?` (每30分钟执行一次)
- **任务状态**: 正常

### 2. 任务参数

- `incremental`: 增量同步（默认，同步最近2小时数据）
- `full`: 完整同步（同步最近30天数据）

## 监控和日志

### 1. 日志查看

同步过程的详细日志会记录在应用日志中，可以通过以下方式查看：

```bash
# 查看应用日志
tail -f logs/yudao-server.log | grep "ExternalDataSync"
```

### 2. 监控指标

- 同步成功/失败次数
- 同步数据量统计
- 连接状态监控
- 同步耗时统计

## 故障排除

### 1. 连接问题

**问题**: 无法连接到外部数据库
**解决方案**:
1. 检查网络连接
2. 验证数据库地址和端口
3. 确认用户名和密码正确
4. 检查防火墙设置

### 2. 数据同步问题

**问题**: 数据同步失败
**解决方案**:
1. 检查表名配置是否正确
2. 验证字段映射配置
3. 确认数据格式兼容性
4. 查看详细错误日志

### 3. 性能问题

**问题**: 同步速度慢
**解决方案**:
1. 调整批量大小配置
2. 优化同步时间窗口
3. 检查数据库连接池配置
4. 考虑增加索引

## 安全注意事项

1. **数据库凭据**: 使用环境变量存储敏感信息
2. **网络安全**: 确保数据传输加密
3. **访问控制**: 限制同步接口的访问权限
4. **数据备份**: 定期备份同步的数据

## 更新日志

### v1.0.0 (2026-01-18)
- ✅ 初始版本发布
- ✅ 支持水质和水文数据同步
- ✅ 提供手动和自动同步功能
- ✅ 实现字段映射和数据转换
- ✅ 添加连接测试和错误处理

## 联系支持

如有问题或建议，请联系开发团队。
