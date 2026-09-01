# 生物多样性系统移动应用开发计划

## 📱 项目概述

基于 **uni-app** 框架开发生物多样性系统移动端应用，为野外调查人员、研究人员和公众提供便捷的物种记录、识别、查询和地图查看功能。

**技术栈**：Vue 3 + uni-app + TypeScript + uView UI

**支持平台**：iOS、Android、H5、微信小程序

---

## 🎯 核心功能模块

### 1. 物种列表与查询 (Species List & Search)

| 功能点 | 描述 | 优先级 |
|--------|------|--------|
| **物种浏览** | 分类浏览植物、动物、真菌物种列表 | P0 |
| **高级搜索** | 按名称、分类、保护等级、分布区域搜索 | P0 |
| **物种详情** | 查看物种详细信息、图片、分布、保护状态 | P0 |
| **离线缓存** | 缓存常用物种数据，支持离线查看 | P1 |
| **收藏夹** | 收藏常见物种，快速访问 | P1 |

**API 对接**：
- `GET /admin-api/bio/species/plants/list` - 植物列表
- `GET /admin-api/bio/species/animals/list` - 动物列表
- `GET /admin-api/bio/species/fungi/list` - 真菌列表
- `GET /admin-api/bio/species/plants/get` - 物种详情
- `GET /admin-api/bio/search/unified` - 统一搜索

---

### 2. 拍照识别与记录 (Photo Recognition & Recording)

| 功能点 | 描述 | 优先级 |
|--------|------|--------|
| **拍照上传** | 调用相机拍摄物种照片，支持多张 | P0 |
| **AI识别** | 基于图像识别技术自动识别物种 | P0 |
| **手动记录** | 手动选择物种并添加观测记录 | P0 |
| **地理定位** | 自动获取GPS坐标和海拔 | P0 |
| **记录详情** | 记录时间、地点、数量、生境、备注 | P0 |
| **照片标注** | 在照片上标注关键特征 | P1 |
| **批量上传** | 支持离线记录，联网后批量同步 | P1 |

**技术实现**：
- uni-app `uni.chooseImage()` / `uni.chooseMedia()` 拍照
- uni-app `uni.getLocation()` 获取GPS坐标
- 调用后端AI识别API（需对接 bio-ai-service）
- 本地 SQLite 存储离线记录

**API 对接**：
- `POST /admin-api/bio/species/plants/create` - 创建植物记录
- `POST /admin-api/bio/species/animals/create` - 创建动物记录
- `POST /admin-api/infra/file/upload` - 上传图片
- `POST /ai-api/v1/species/identify` - AI物种识别（需开发）

---

### 3. 野外调查 (Field Survey)

| 功能点 | 描述 | 优先级 |
|--------|------|--------|
| **调查任务** | 查看和管理调查任务列表 | P0 |
| **样方调查** | 按样方记录物种分布和数量 | P0 |
| **样线调查** | 沿样线记录物种观测点 | P0 |
| **调查表单** | 自定义调查表单和字段 | P1 |
| **轨迹记录** | 记录调查路线GPS轨迹 | P1 |
| **团队协作** | 多人协同调查，数据实时同步 | P2 |
| **数据导出** | 导出调查数据为Excel/CSV | P1 |

**数据结构**：
```typescript
interface SurveyTask {
  id: number
  name: string
  type: 'quadrat' | 'transect' | 'general'
  startDate: string
  endDate: string
  location: string
  status: 'pending' | 'in_progress' | 'completed'
  records: SurveyRecord[]
}

interface SurveyRecord {
  id: number
  taskId: number
  speciesId: number
  speciesName: string
  count: number
  latitude: number
  longitude: number
  altitude: number
  habitat: string
  photos: string[]
  recordTime: string
  recorder: string
}
```

**API 对接**：
- `GET /admin-api/animal/monitor/bird/list` - 鸟类监测列表
- `GET /admin-api/animal/monitor/mammal/list` - 哺乳动物监测列表
- `POST /admin-api/animal/monitor/bird/create` - 创建监测记录
- 需开发新的调查任务管理API

---

### 4. 地图查看 (Map Viewing)

| 功能点 | 描述 | 优先级 |
|--------|------|--------|
| **底图切换** | 支持卫星影像、地形图、街道图 | P0 |
| **物种分布** | 在地图上显示物种分布点 | P0 |
| **图层控制** | 开关不同物种类别图层 | P0 |
| **热力图** | 显示物种密度热力图 | P1 |
| **保护区边界** | 显示自然保护区边界 | P1 |
| **离线地图** | 下载离线地图瓦片 | P2 |
| **空间查询** | 框选区域查询物种 | P1 |
| **导航功能** | 导航到物种观测点 | P2 |

**技术实现**：
- 使用高德地图 uni-app 插件或腾讯地图
- 集成 GeoServer WMS/WMTS 图层
- Leaflet.js 或原生地图组件

**API 对接**：
- `GET /admin-api/webgis/layer/list` - 获取图层列表
- `GET /admin-api/webgis/geoserver/proxy` - GeoServer代理
- `GET /admin-api/webgis/statistics/species-distribution` - 物种分布统计
- `POST /admin-api/webgis/geocode/reverse` - 逆地理编码

---

### 5. 数据统计与分析 (Statistics & Analysis)

| 功能点 | 描述 | 优先级 |
|--------|------|--------|
| **个人统计** | 我的记录数、物种数、调查次数 | P0 |
| **物种统计** | 按分类、保护等级统计物种数量 | P1 |
| **时间趋势** | 记录数量时间趋势图表 | P1 |
| **排行榜** | 记录数量排行榜 | P2 |
| **数据可视化** | 图表展示统计数据 | P1 |

**API 对接**：
- `GET /admin-api/bio/statistics/overview` - 统计概览
- `GET /admin-api/animal/statistics/overview` - 动物统计
- `GET /admin-api/webgis/statistics/overview` - 地理统计

---

### 6. 用户中心 (User Center)

| 功能点 | 描述 | 优先级 |
|--------|------|--------|
| **登录注册** | 手机号/账号密码登录，支持第三方登录 | P0 |
| **个人资料** | 编辑头像、昵称、单位、专业领域 | P0 |
| **我的记录** | 查看我的所有物种记录 | P0 |
| **我的调查** | 查看我的调查任务 | P0 |
| **设置中心** | 语言、主题、通知、缓存管理 | P1 |
| **帮助文档** | 使用指南和常见问题 | P1 |
| **版本更新** | 检查更新和版本说明 | P1 |

**API 对接**：
- `POST /admin-api/system/auth/login` - 登录
- `POST /admin-api/system/auth/logout` - 登出
- `GET /admin-api/system/user/profile/get` - 获取用户信息
- `PUT /admin-api/system/user/profile/update` - 更新用户信息

---

## 🏗️ 技术架构设计

### 1. 项目结构

```
yudao-ui-biodiversity-mobile/
├── src/
│   ├── pages/                    # 页面
│   │   ├── index/               # 首页
│   │   ├── species/             # 物种模块
│   │   │   ├── list.vue        # 物种列表
│   │   │   ├── detail.vue      # 物种详情
│   │   │   └── search.vue      # 物种搜索
│   │   ├── survey/              # 调查模块
│   │   │   ├── tasks.vue       # 调查任务
│   │   │   ├── record.vue      # 记录调查
│   │   │   └── camera.vue      # 拍照识别
│   │   ├── map/                 # 地图模块
│   │   │   ├── index.vue       # 地图主页
│   │   │   └── layers.vue      # 图层管理
│   │   ├── statistics/          # 统计模块
│   │   │   └── index.vue       # 统计首页
│   │   └── user/                # 用户模块
│   │       ├── login.vue       # 登录
│   │       ├── profile.vue     # 个人资料
│   │       └── settings.vue    # 设置
│   ├── components/              # 组件
│   │   ├── species-card/       # 物种卡片
│   │   ├── photo-uploader/     # 照片上传
│   │   ├── map-viewer/         # 地图查看器
│   │   └── chart/              # 图表组件
│   ├── api/                     # API接口
│   │   ├── species.ts          # 物种API
│   │   ├── survey.ts           # 调查API
│   │   ├── map.ts              # 地图API
│   │   ├── user.ts             # 用户API
│   │   └── upload.ts           # 上传API
│   ├── store/                   # 状态管理
│   │   ├── modules/
│   │   │   ├── user.ts         # 用户状态
│   │   │   ├── species.ts      # 物种状态
│   │   │   └── survey.ts       # 调查状态
│   │   └── index.ts
│   ├── utils/                   # 工具函数
│   │   ├── request.ts          # 请求封装
│   │   ├── auth.ts             # 认证工具
│   │   ├── location.ts         # 定位工具
│   │   ├── storage.ts          # 本地存储
│   │   └── permission.ts       # 权限工具
│   ├── static/                  # 静态资源
│   │   ├── images/
│   │   └── icons/
│   ├── uni_modules/             # uni-app插件
│   ├── App.vue
│   ├── main.ts
│   ├── manifest.json            # 应用配置
│   └── pages.json               # 页面配置
├── .env.development             # 开发环境配置
├── .env.production              # 生产环境配置
├── tsconfig.json
├── package.json
└── README.md
```

### 2. 技术选型

| 类别 | 技术 | 说明 |
|------|------|------|
| **框架** | uni-app | 跨平台开发框架 |
| **语言** | TypeScript | 类型安全 |
| **UI库** | uView UI 3.0 | uni-app UI组件库 |
| **状态管理** | Pinia | Vue 3官方推荐 |
| **地图** | 高德地图/腾讯地图 | 原生地图组件 |
| **图表** | uCharts | uni-app图表库 |
| **HTTP** | uni.request | uni-app网络请求 |
| **存储** | uni.storage | 本地存储 |
| **数据库** | SQLite (plus.sqlite) | 离线数据存储 |

### 3. 核心功能实现

#### 3.1 拍照识别流程

```typescript
// 拍照识别流程
async function captureAndIdentify() {
  // 1. 拍照
  const photo = await uni.chooseImage({
    count: 1,
    sourceType: ['camera']
  })
  
  // 2. 获取GPS定位
  const location = await uni.getLocation({
    type: 'gcj02'
  })
  
  // 3. 上传图片
  const imageUrl = await uploadImage(photo.tempFilePaths[0])
  
  // 4. AI识别
  const species = await identifySpecies(imageUrl)
  
  // 5. 创建记录
  await createRecord({
    speciesId: species.id,
    imageUrl,
    latitude: location.latitude,
    longitude: location.longitude,
    altitude: location.altitude,
    recordTime: new Date().toISOString()
  })
}
```

#### 3.2 离线数据同步

```typescript
// 离线数据同步策略
class OfflineSync {
  // 保存离线记录
  async saveOfflineRecord(record: SurveyRecord) {
    const db = await this.getDatabase()
    await db.insert('offline_records', record)
  }
  
  // 同步到服务器
  async syncToServer() {
    const db = await this.getDatabase()
    const records = await db.query('offline_records')
    
    for (const record of records) {
      try {
        await api.createRecord(record)
        await db.delete('offline_records', record.id)
      } catch (error) {
        console.error('同步失败:', error)
      }
    }
  }
  
  // 监听网络状态
  watchNetworkStatus() {
    uni.onNetworkStatusChange((res) => {
      if (res.isConnected) {
        this.syncToServer()
      }
    })
  }
}
```

#### 3.3 地图集成

```typescript
// 地图组件封装
<template>
  <map
    :latitude="center.lat"
    :longitude="center.lng"
    :markers="markers"
    :polyline="polylines"
    @markertap="onMarkerTap"
  />
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getSpeciesDistribution } from '@/api/map'

const markers = ref([])

onMounted(async () => {
  // 加载物种分布点
  const data = await getSpeciesDistribution()
  markers.value = data.map(item => ({
    id: item.id,
    latitude: item.latitude,
    longitude: item.longitude,
    iconPath: '/static/icons/marker.png',
    width: 30,
    height: 30,
    callout: {
      content: item.speciesName,
      display: 'BYCLICK'
    }
  }))
})
</script>
```

---

## 📋 开发计划

### Phase 1: 基础框架搭建 (2周)

**Week 1-2**
- [ ] 初始化 uni-app 项目，配置 TypeScript
- [ ] 集成 uView UI 组件库
- [ ] 搭建项目目录结构
- [ ] 封装 HTTP 请求工具（支持租户ID、Token）
- [ ] 实现登录/注册功能
- [ ] 配置多环境（开发/测试/生产）

**交付物**：
- 可运行的项目框架
- 登录功能完成
- API请求工具封装

---

### Phase 2: 物种模块开发 (3周)

**Week 3-4**
- [ ] 物种列表页面（植物、动物、真菌）
- [ ] 物种详情页面
- [ ] 物种搜索功能
- [ ] 收藏功能
- [ ] 离线缓存机制

**Week 5**
- [ ] 物种分类浏览
- [ ] 高级筛选功能
- [ ] 图片预览和缩放

**交付物**：
- 完整的物种浏览和查询功能
- 离线缓存支持

---

### Phase 3: 拍照识别与记录 (3周)

**Week 6-7**
- [ ] 相机调用和照片上传
- [ ] GPS定位获取
- [ ] 手动创建物种记录
- [ ] 记录列表和详情

**Week 8**
- [ ] AI物种识别集成
- [ ] 照片标注功能
- [ ] 批量上传和离线同步

**交付物**：
- 拍照记录功能
- AI识别功能
- 离线记录同步

---

### Phase 4: 野外调查模块 (3周)

**Week 9-10**
- [ ] 调查任务列表
- [ ] 样方调查表单
- [ ] 样线调查记录
- [ ] GPS轨迹记录

**Week 11**
- [ ] 自定义调查表单
- [ ] 调查数据导出
- [ ] 团队协作功能（可选）

**交付物**：
- 完整的野外调查功能
- 数据导出功能

---

### Phase 5: 地图模块 (2周)

**Week 12-13**
- [ ] 集成高德/腾讯地图
- [ ] 物种分布点展示
- [ ] 图层控制
- [ ] 空间查询功能
- [ ] 保护区边界展示

**交付物**：
- 地图查看和交互功能
- 物种分布可视化

---

### Phase 6: 统计与用户中心 (2周)

**Week 14**
- [ ] 个人统计页面
- [ ] 物种统计图表
- [ ] 时间趋势分析

**Week 15**
- [ ] 用户资料编辑
- [ ] 设置中心
- [ ] 帮助文档
- [ ] 版本更新检查

**交付物**：
- 统计分析功能
- 用户中心完善

---

### Phase 7: 测试与优化 (2周)

**Week 16**
- [ ] 功能测试
- [ ] 性能优化
- [ ] 兼容性测试（iOS/Android）
- [ ] Bug修复

**Week 17**
- [ ] 用户体验优化
- [ ] 界面美化
- [ ] 文档编写
- [ ] 发布准备

**交付物**：
- 测试报告
- 优化后的应用
- 用户手册

---

## 🔌 后端API需求

### 需要新增的API

| API | 方法 | 描述 |
|-----|------|------|
| `/admin-api/survey/task/list` | GET | 获取调查任务列表 |
| `/admin-api/survey/task/create` | POST | 创建调查任务 |
| `/admin-api/survey/record/create` | POST | 创建调查记录 |
| `/admin-api/survey/record/batch-upload` | POST | 批量上传离线记录 |
| `/ai-api/v1/species/identify` | POST | AI物种识别 |
| `/admin-api/webgis/layer/mobile` | GET | 获取移动端图层配置 |
| `/admin-api/user/favorites/add` | POST | 添加收藏 |
| `/admin-api/user/favorites/list` | GET | 获取收藏列表 |

### 需要优化的API

| API | 优化内容 |
|-----|----------|
| `/admin-api/bio/species/*/list` | 添加分页、排序、筛选参数 |
| `/admin-api/bio/species/*/get` | 优化返回数据结构，减少冗余 |
| `/admin-api/infra/file/upload` | 支持移动端图片压缩和批量上传 |

---

## 📱 UI/UX设计规范

### 1. 设计原则

- **简洁高效**：野外使用场景，操作简单快捷
- **视觉清晰**：户外强光下可读性强
- **离线优先**：支持无网络环境使用
- **数据安全**：本地加密存储敏感数据

### 2. 色彩方案

```scss
// 主色调 - 自然绿色系
$primary: #10b981;      // 翠绿色
$success: #059669;      // 深绿色
$warning: #f59e0b;      // 琥珀色
$danger: #ef4444;       // 红色
$info: #3b82f6;         // 蓝色

// 中性色
$text-primary: #1f2937;
$text-secondary: #6b7280;
$bg-primary: #ffffff;
$bg-secondary: #f3f4f6;
$border: #e5e7eb;
```

### 3. 页面布局

- **底部导航**：首页、物种、调查、地图、我的
- **顶部导航**：标题、搜索、操作按钮
- **卡片式设计**：物种列表、记录列表使用卡片
- **大按钮**：野外操作使用大尺寸按钮（易点击）

### 4. 图标系统

使用 **uni-icons** 或 **iconfont**，统一图标风格

---

## 🔒 安全与权限

### 1. 数据安全

- Token 本地加密存储
- 敏感数据（GPS坐标）加密传输
- 照片水印（可选）
- 数据备份机制

### 2. 权限管理

| 权限 | 说明 |
|------|------|
| **相机** | 拍照功能必需 |
| **位置** | GPS定位必需 |
| **存储** | 照片保存和离线数据 |
| **网络** | 数据同步 |

### 3. 多租户支持

- 登录时选择租户（保护区/机构）
- 请求头自动携带 `tenant-id`
- 数据隔离

---

## 📊 性能优化

### 1. 图片优化

- 拍照后自动压缩（最大1920px）
- 缩略图生成
- 懒加载

### 2. 数据缓存

- 物种列表缓存（24小时）
- 图片本地缓存
- 离线地图瓦片

### 3. 网络优化

- 请求防抖和节流
- 批量上传
- 断点续传

---

## 🧪 测试计划

### 1. 单元测试

- API接口测试
- 工具函数测试
- 组件测试

### 2. 集成测试

- 登录流程
- 拍照记录流程
- 离线同步流程

### 3. 兼容性测试

| 平台 | 版本 |
|------|------|
| iOS | 12.0+ |
| Android | 5.0+ |
| 微信小程序 | 最新版 |

### 4. 性能测试

- 启动时间 < 3秒
- 列表滚动流畅（60fps）
- 照片上传 < 5秒

---

## 📦 发布与部署

### 1. 应用商店发布

- **iOS**: App Store
- **Android**: 应用宝、华为应用市场、小米应用商店
- **微信小程序**: 微信公众平台

### 2. 版本管理

- 使用语义化版本号（v1.0.0）
- 版本更新日志
- 热更新支持（wgt包）

### 3. 监控与反馈

- 集成错误监控（Sentry）
- 用户反馈入口
- 数据统计（友盟/神策）

---

## 💰 成本估算

| 项目 | 成本 | 说明 |
|------|------|------|
| **开发人员** | 2人 × 4个月 | 前端开发工程师 |
| **UI设计** | 1人 × 2周 | UI/UX设计师 |
| **测试** | 1人 × 2周 | QA测试工程师 |
| **服务器** | ¥500/月 | 云服务器（可选） |
| **地图服务** | ¥0-1000/月 | 高德/腾讯地图API |
| **应用商店** | ¥688 | iOS开发者账号 |
| **域名SSL** | ¥100/年 | HTTPS证书 |

**总计**：约 **¥50,000 - ¥80,000**（不含人力成本）

---

## 📚 参考资料

### 1. 技术文档

- [uni-app 官方文档](https://uniapp.dcloud.net.cn/)
- [uView UI 文档](https://www.uviewui.com/)
- [Vue 3 文档](https://cn.vuejs.org/)
- [TypeScript 文档](https://www.typescriptlang.org/)

### 2. 地图SDK

- [高德地图 uni-app 插件](https://lbs.amap.com/api/uni-app/summary)
- [腾讯地图 uni-app 插件](https://lbs.qq.com/mobile/uniApp/uniAppGuide/uniAppStart)

### 3. 类似应用参考

- iNaturalist（全球物种观测平台）
- 中国观鸟记录中心
- 花伴侣（植物识别）

---

## 🎯 成功指标

### 1. 功能指标

- ✅ 支持3大物种类别（植物、动物、真菌）
- ✅ AI识别准确率 > 80%
- ✅ 离线功能可用性 > 95%
- ✅ 地图加载速度 < 2秒

### 2. 用户指标

- 📱 日活用户 > 100
- 📸 日均记录数 > 500
- ⭐ 应用商店评分 > 4.5
- 📊 用户留存率（30天）> 60%

### 3. 技术指标

- ⚡ 应用启动时间 < 3秒
- 🐛 崩溃率 < 0.5%
- 📦 安装包大小 < 50MB
- 🔋 电池消耗 < 5%/小时

---

## 📝 总结

本开发计划涵盖了生物多样性系统移动应用的完整开发流程，从需求分析、技术选型、功能设计到开发计划和测试发布。

**核心优势**：
1. ✅ **跨平台**：一套代码支持iOS、Android、小程序
2. ✅ **离线优先**：野外无网络环境可正常使用
3. ✅ **AI赋能**：智能物种识别，提升记录效率
4. ✅ **地图集成**：可视化物种分布，支持空间分析
5. ✅ **数据同步**：离线记录自动同步到云端

**预计开发周期**：**17周（约4个月）**

**建议优先级**：
- **P0（必须）**：物种列表、拍照记录、GPS定位、地图查看
- **P1（重要）**：AI识别、野外调查、离线同步、统计分析
- **P2（可选）**：团队协作、离线地图、导航功能

---

**文档版本**：v1.0  
**创建日期**：2026-02-03  
**作者**：Cascade AI  
**状态**：待评审
