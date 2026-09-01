# 生物多样性系统移动应用开发计划

## 📱 项目概述

基于 **uni-app** 框架开发生物多样性系统移动端应用，为野外调查人员、研究人员和公众提供便捷的物种记录、识别、查询和地图查看功能。移动端与现有管理后台共享同一套后端 API（`yudao-module-bio`、`yudao-module-animal`、`yudao-module-webgis`）及 AI 微服务（`bio-ai-service`），实现数据一体化管理。

**技术栈**：Vue 3 + uni-app + TypeScript + uView UI + Pinia

**支持平台**：iOS、Android、H5、微信小程序

**配套文档**：
- [AI 物种识别模型分析](./AI_SPECIES_IDENTIFICATION_MODELS.md)
- [移动端 WebGIS 集成方案](./MOBILE_WEBGIS_INTEGRATION_PLAN.md)
- [用户贡献与审核系统](./USER_CONTRIBUTION_AND_VERIFICATION_SYSTEM.md)

---

## 🗂️ 现有后端模块概览

> 移动端 **不需要从零构建后端**，应优先复用以下已有模块的 API。所有接口通过网关统一加 `/admin-api` 前缀。

| 后端模块 | 控制器基路径 | 主要能力 |
|----------|-------------|----------|
| **yudao-module-bio** | `/bio/species/plants` `/bio/species/animals` `/bio/species/fungi` | 植物/动物/真菌 CRUD、分页、导入导出、批量上传图片 |
| **yudao-module-bio** | `/bio/classification` | 分类树、层级查询 (Kingdom→Phylum→Class→Order→Family→Genus) |
| **yudao-module-bio** | `/bio/search` | 统一搜索 (`/unified`)、快速搜索 (`/quick`) |
| **yudao-module-bio** | `/bio/statistics` | 物种统计概览、保护等级分布、媒体统计、最近添加物种 |
| **yudao-module-animal** | `/animal/bird-monitor` | 鸟类监测 CRUD、鸟体测量、样点/样线调查细节、红外相机记录 |
| **yudao-module-animal** | `/animal/mammal-monitor` | 兽类监测 CRUD、物种明细子表 |
| **yudao-module-animal** | `/animal/statistics` | 动物监测统计概览 |
| **yudao-module-webgis** | `/webgis/layer` | 图层 CRUD、列表、GeoServer 工作空间 |
| **yudao-module-webgis** | `/webgis/geoserver` | WMS/WFS 代理、Capabilities |
| **yudao-module-webgis** | `/webgis/map-setting` | 地图设置 CRUD、默认地图 |
| **yudao-module-webgis** | `/webgis/geocode` | 地址搜索、逆地理编码、坐标定位 |
| **yudao-module-webgis** | `/webgis/datasource` | 数据源管理 |
| **yudao-module-webgis** | `/webgis/statistics` | WebGIS 统计概览 |
| **bio-ai-service** (FastAPI) | `http://localhost:8000/ai-api/v1` | AI 物种识别、数据分析、知识库问答（Python 微服务） |
| **系统模块** | `/system/auth` `/system/user` | 登录/登出/用户信息 |
| **基础设施** | `/infra/file` | 文件上传/下载 |

### 关键数据模型

**物种表（bio_plants / bio_animals / bio_fungi）** 通用字段：
`speciesNameLatin` · `chineseName` · `alias` · `morphology` · `habitat` · `distributionDescription` · `usageInfo` · `protectionLevel` · `endangeredLevel` · `displayed` · 多种图片 URL · `genusId`（关联分类体系）

**分布表（bio_plant_distribution / bio_animal_distribution / bio_fungi_distribution）**：
`plantId/animalId/fungiId` · `province` · `city` · `county` · `latitude` · `longitude` · `count` · `recordDate` · `recorder`

**图片表（bio_images）**：
`organismType` · `organismId` · `imagePath` · `title` · `description` · `captureDate` · `photographer` · `latitude` · `longitude`

**分类体系（bio_classification）**：
层级结构 Kingdom → Phylum → Class → Order → Family → Genus，支持 `tree`、`list-by-level`、`list-by-parent-name` 查询

**动物监测（bird_observation_event + 子表）**：
鸟体测量 (Measurement)、样点/样线调查细节 (SurveyDetail)、红外相机记录 (CameraTrapRecord)

**兽类监测（monitor_record_main + 子表）**：
物种明细 (MonitorRecordSpecies)

---

## 🎯 核心功能模块

### 1. 物种列表与查询 (Species List & Search)

| 功能点 | 描述 | 优先级 |
|--------|------|--------|
| **物种浏览** | 分类浏览植物、动物、真菌物种列表 | P0 |
| **分类树导航** | 按分类层级（门→纲→目→科→属）浏览 | P0 |
| **高级搜索** | 按名称、拉丁名、分类、保护等级、濒危等级搜索 | P0 |
| **统一搜索** | 一个搜索框同时搜索植物/动物/真菌 | P0 |
| **物种详情** | 查看形态特征、分布、保护状态、多角度图片 | P0 |
| **离线缓存** | 缓存常用物种数据，支持离线查看 | P1 |
| **收藏夹** | 收藏常见物种，快速访问 | P1 |

**API 对接（已有）**：

| 接口 | 方法 | 描述 |
|------|------|------|
| `/bio/species/plants/page` | GET | 植物分页列表（支持筛选） |
| `/bio/species/animals/page` | GET | 动物分页列表 |
| `/bio/species/fungi/page` | GET | 真菌分页列表 |
| `/bio/species/plants/get?id=` | GET | 植物详情 |
| `/bio/species/animals/get?id=` | GET | 动物详情 |
| `/bio/species/fungi/get?id=` | GET | 真菌详情 |
| `/bio/search/unified?keyword=` | GET | 跨物种统一搜索 |
| `/bio/search/quick?keyword=` | GET | 搜索建议（每类最多5条） |
| `/bio/classification/tree?type=` | GET | 分类树 |
| `/bio/classification/list-by-level?level=&type=` | GET | 按层级获取分类 |
| `/bio/classification/list-by-parent-name` | GET | 级联筛选 |
| `/bio/statistics/protection-levels?speciesType=` | GET | 保护等级分布 |

**需新增 API**：

| 接口 | 方法 | 描述 |
|------|------|------|
| `/bio/species/plants/app-page` | GET | 移动端优化分页（精简字段、含缩略图） |
| `/bio/species/favorites/add` | POST | 添加收藏 |
| `/bio/species/favorites/list` | GET | 收藏列表 |
| `/bio/species/favorites/remove` | DELETE | 取消收藏 |

---

### 2. 拍照识别与记录 (Photo Recognition & Recording)

| 功能点 | 描述 | 优先级 |
|--------|------|--------|
| **拍照上传** | 调用相机拍摄物种照片，支持多张 | P0 |
| **AI识别** | 基于 Plant.id + iNaturalist 混合架构识别 | P0 |
| **手动记录** | 手动选择物种并添加观测记录 | P0 |
| **地理定位** | 自动获取GPS坐标和海拔 | P0 |
| **记录详情** | 记录时间、地点、数量、生境、物候期、备注 | P0 |
| **用户贡献** | 识别后可"添加到物种数据库"（含审核流程） | P1 |
| **照片标注** | 在照片上标注关键特征 | P1 |
| **批量上传** | 支持离线记录，联网后批量同步 | P1 |

**技术实现**：
- `uni.chooseImage()` / `uni.chooseMedia()` 拍照
- `uni.getLocation({ type: 'gcj02' })` 获取GPS坐标
- bio-ai-service 混合 AI 识别：优先云端 API（Plant.id/iNaturalist），高置信度离线 TensorFlow Lite 模型兜底
- 本地 SQLite 存储离线记录
- 详见 [AI 物种识别模型分析](./AI_SPECIES_IDENTIFICATION_MODELS.md)

**API 对接（已有）**：

| 接口 | 方法 | 描述 |
|------|------|------|
| `/bio/species/plants/create` | POST | 创建植物记录 |
| `/bio/species/animals/create` | POST | 创建动物记录 |
| `/bio/species/fungi/create` | POST | 创建真菌记录 |
| `/bio/species/plants/batch-upload-images` | POST | 批量上传植物图片 |
| `/bio/species/animals/batch-upload-images` | POST | 批量上传动物图片 |
| `/bio/species/animals/batch-upload-videos` | POST | 批量上传动物视频 |
| `/infra/file/upload` | POST | 通用文件上传 |

**需新增 API**：

| 接口 | 方法 | 描述 |
|------|------|------|
| `/ai-api/v1/species/identify` | POST | AI 物种识别（bio-ai-service） |
| `/bio/contribution/submit` | POST | 用户贡献提交（含审核队列） |
| `/bio/contribution/my-list` | GET | 我的贡献列表 |
| `/bio/observation/create` | POST | 创建野外观测记录 |
| `/bio/observation/batch-sync` | POST | 批量同步离线记录 |

**拍照识别流程**：

```typescript
async function captureAndIdentify() {
  // 1. 拍照
  const photo = await uni.chooseImage({ count: 3, sourceType: ['camera', 'album'] })
  
  // 2. 获取GPS定位
  const location = await uni.getLocation({ type: 'gcj02', altitude: true })
  
  // 3. 上传图片到文件服务
  const imageUrls = await Promise.all(
    photo.tempFilePaths.map(path => uploadImage(path))
  )
  
  // 4. 调用 bio-ai-service 识别
  const result = await identifySpecies({
    imageUrls,
    latitude: location.latitude,
    longitude: location.longitude
  })
  // result: { speciesId, scientificName, chineseName, confidence, alternatives[] }
  
  // 5. 用户确认/修正后创建记录
  if (result.confidence >= 0.7) {
    await createObservation({
      speciesId: result.speciesId,
      speciesType: result.speciesType, // 'plant' | 'animal' | 'fungi'
      imageUrls,
      latitude: location.latitude,
      longitude: location.longitude,
      altitude: location.altitude,
      aiConfidence: result.confidence,
      observationTime: new Date().toISOString()
    })
  }
}
```

---

### 3. 野外调查 (Field Survey)

| 功能点 | 描述 | 优先级 |
|--------|------|--------|
| **调查任务** | 查看和管理调查任务列表 | P0 |
| **鸟类监测** | 对接已有鸟类监测模块（样点/样线/红外相机） | P0 |
| **兽类监测** | 对接已有兽类监测模块 | P0 |
| **样方调查** | 按样方记录物种分布和数量 | P0 |
| **样线调查** | 沿样线记录物种观测点 | P0 |
| **GPS轨迹记录** | 记录调查路线GPS轨迹 | P1 |
| **自定义调查表单** | 可配置的调查字段 | P1 |
| **数据导出** | 导出调查数据为Excel/CSV | P1 |
| **团队协作** | 多人协同调查，数据实时同步 | P2 |

**数据结构（对齐后端）**：

```typescript
// 鸟类监测（对应 bird_observation_event）
interface BirdMonitorRecord {
  id: number
  eventDate: string           // 观测日期
  observer: string            // 观测者
  locationName: string        // 地点名称
  longitude: number
  latitude: number
  altitude: number
  weather: string
  temperature: number
  observationGoal: string     // 观测目标
  observationMethod: string   // 观测方法 (样点法/样线法/分区调查)
  reportId: string
  notes: string
  surveyDetails: SurveyDetail[]
  measurements: Measurement[]
  cameraTrapRecords: CameraTrapRecord[]
}

interface SurveyDetail {
  sampleCode: string           // 样方/线/点编号
  habitatType: string          // 生境类型
  disturbanceType: string      // 人为干扰类型
  startTime: string
  endTime: string
  scientificName: string       // 种名(中文)
  latinName: string
  orderName: string
  familyName: string
  countAdult: number
  countJuvenile: number
  distanceMeasure: number
  behaviorType: string
}

// 通用观测记录
interface FieldObservation {
  id: number
  taskId?: number
  speciesId: number
  speciesType: 'plant' | 'animal' | 'fungi'
  speciesName: string
  latinName: string
  count: number
  latitude: number
  longitude: number
  altitude: number
  habitat: string
  photos: string[]
  observationTime: string
  recorder: string
  phenology?: string          // 物候期
  synced: boolean             // 是否已同步
}
```

**API 对接（已有）**：

| 接口 | 方法 | 描述 |
|------|------|------|
| `/animal/bird-monitor/page` | GET | 鸟类监测分页 |
| `/animal/bird-monitor/get?id=` | GET | 鸟类监测详情 |
| `/animal/bird-monitor/create` | POST | 创建鸟类监测 |
| `/animal/bird-monitor/survey-detail/list-by-event-id` | GET | 样点/样线调查细节 |
| `/animal/bird-monitor/measurement/list-by-event-id` | GET | 鸟体测量数据 |
| `/animal/bird-monitor/camera-trap-record/list-by-event-id` | GET | 红外相机记录 |
| `/animal/mammal-monitor/page` | GET | 兽类监测分页 |
| `/animal/mammal-monitor/get?id=` | GET | 兽类监测详情 |
| `/animal/mammal-monitor/create` | POST | 创建兽类监测 |
| `/animal/mammal-monitor/monitor-record-species/list-by-record-id` | GET | 物种明细 |

**需新增 API**：

| 接口 | 方法 | 描述 |
|------|------|------|
| `/bio/survey/task/page` | GET | 调查任务分页 |
| `/bio/survey/task/create` | POST | 创建调查任务 |
| `/bio/survey/task/update-status` | PUT | 更新任务状态 |
| `/bio/survey/observation/batch-sync` | POST | 批量同步离线观测记录 |
| `/bio/survey/track/upload` | POST | 上传 GPS 轨迹 |

---

### 4. 地图查看 (Map Viewing)

> 详细方案见 [移动端 WebGIS 集成方案](./MOBILE_WEBGIS_INTEGRATION_PLAN.md)

| 功能点 | 描述 | 优先级 |
|--------|------|--------|
| **底图切换** | 支持卫星影像、地形图、街道图 | P0 |
| **物种分布** | 在地图上显示物种分布点（标记/聚合） | P0 |
| **图层控制** | 开关不同物种类别图层、调节透明度 | P0 |
| **附近物种** | 基于当前位置查询附近物种 | P0 |
| **热力图** | 显示物种密度热力图 | P1 |
| **保护区边界** | 通过 WMS 叠加保护区边界图层 | P1 |
| **空间查询** | 框选区域查询物种 | P1 |
| **离线地图** | 下载离线地图瓦片 | P2 |
| **导航功能** | 导航到物种观测点 | P2 |

**技术实现**（混合架构）：
- 基础底图：高德/腾讯地图原生组件（移动端性能最优）
- GeoServer 图层叠加：通过后端 WMS 代理获取瓦片
- 物种分布：从 bio 模块查询分布数据，渲染为 markers/heatmap
- 离线瓦片：SQLite 本地缓存

**API 对接（已有）**：

| 接口 | 方法 | 描述 |
|------|------|------|
| `/webgis/layer/list` | GET | 获取图层列表 |
| `/webgis/layer/get?id=` | GET | 图层详情 |
| `/webgis/geoserver/wms` | GET | WMS 代理 |
| `/webgis/geoserver/wfs` | GET | WFS 代理 |
| `/webgis/map-setting/default` | GET | 默认地图设置 |
| `/webgis/map-setting/list` | GET | 地图配置列表 |
| `/webgis/geocode/search?query=` | GET | 地址搜索 |
| `/webgis/geocode/reverse?longitude=&latitude=` | GET | 逆地理编码 |
| `/webgis/statistics/overview` | GET | WebGIS 统计概览 |

**需新增 API**：

| 接口 | 方法 | 描述 |
|------|------|------|
| `/webgis/mobile/layers?type=` | GET | 移动端优化图层配置 |
| `/webgis/mobile/wms` | GET | 移动端 WMS 代理（PNG8、512x512） |
| `/bio/mobile/map/species-distribution` | GET | 物种分布点 GeoJSON |
| `/bio/mobile/map/species-heatmap` | GET | 物种密度热力图数据 |
| `/bio/mobile/map/nearby-species` | GET | 附近物种查询 |

---

### 5. 用户贡献与审核 (User Contribution & Verification)

> 详细方案见 [用户贡献与审核系统](./USER_CONTRIBUTION_AND_VERIFICATION_SYSTEM.md)

| 功能点 | 描述 | 优先级 |
|--------|------|--------|
| **照片贡献** | AI识别后可将照片/分布信息提交到物种数据库 | P1 |
| **GPS 分布更新** | 照片 GPS 自动更新物种分布记录 | P1 |
| **自动质检** | GPS 验证、重复检测、AI 置信度检查 | P1 |
| **三级审核** | 自动通过/社区审核/专家审核 | P1 |
| **信誉系统** | 用户贡献积分、等级、徽章 | P2 |
| **我的贡献** | 查看贡献状态、审核结果 | P1 |

**需新增 API**：

| 接口 | 方法 | 描述 |
|------|------|------|
| `/bio/contribution/submit` | POST | 提交贡献 |
| `/bio/contribution/my-contributions` | GET | 我的贡献列表 |
| `/bio/contribution/review/queue` | GET | 审核队列（审核员） |
| `/bio/contribution/review/submit-review` | POST | 提交审核意见 |
| `/bio/user-reputation/my-stats` | GET | 我的信誉统计 |

---

### 6. 数据统计与分析 (Statistics & Analysis)

| 功能点 | 描述 | 优先级 |
|--------|------|--------|
| **首页仪表盘** | 总物种数、总记录数、最近添加物种 | P0 |
| **个人统计** | 我的记录数、物种数、调查次数 | P0 |
| **物种统计** | 按分类、保护等级统计物种数量 | P1 |
| **媒体统计** | 图片/视频总量、分类统计 | P1 |
| **监测统计** | 鸟类/兽类监测数据汇总 | P1 |
| **时间趋势** | 记录数量时间趋势图表 | P1 |

**API 对接（已有）**：

| 接口 | 方法 | 描述 |
|------|------|------|
| `/bio/statistics/overview` | GET | 物种统计概览 |
| `/bio/statistics/media-overview` | GET | 媒体统计概览 |
| `/bio/statistics/protection-levels?speciesType=` | GET | 保护等级分布 |
| `/bio/statistics/recent-species?limit=` | GET | 最近添加物种 |
| `/animal/statistics/overview` | GET | 动物监测统计概览 |
| `/webgis/statistics/overview` | GET | WebGIS 统计概览 |

---

### 7. 用户中心 (User Center)

| 功能点 | 描述 | 优先级 |
|--------|------|--------|
| **登录注册** | 手机号/账号密码登录，支持第三方登录 | P0 |
| **多租户** | 登录时选择租户（保护区/机构），请求自动携带 `tenant-id` | P0 |
| **个人资料** | 编辑头像、昵称、单位、专业领域 | P0 |
| **我的记录** | 查看我的所有物种观测记录 | P0 |
| **我的调查** | 查看我的调查任务 | P0 |
| **我的贡献** | 贡献统计、信誉分、徽章 | P1 |
| **设置中心** | 语言、主题、通知、缓存管理、离线设置 | P1 |
| **版本更新** | 检查更新和版本说明 | P1 |

**API 对接（已有）**：

| 接口 | 方法 | 描述 |
|------|------|------|
| `/system/auth/login` | POST | 登录 |
| `/system/auth/logout` | POST | 登出 |
| `/system/user/profile/get` | GET | 获取用户信息 |
| `/system/user/profile/update` | PUT | 更新用户信息 |
| `/system/tenant/get-id-by-name` | GET | 根据租户名获取ID |

---

## 🏗️ 技术架构设计

### 1. 整体架构

```
┌───────────────────────────────────────────────────────────┐
│                   Mobile App (uni-app)                     │
│  Vue 3 + TypeScript + Pinia + uView UI                    │
├───────────────────────────────────────────────────────────┤
│  页面层：首页 | 物种 | 调查 | 地图 | 我的                   │
│  组件层：物种卡片 | 照片上传 | 地图查看器 | 图表 | 审核卡片  │
│  API 层：request.ts (统一请求封装, tenant-id, token)       │
│  状态层：Pinia (user, species, survey, map, contribution) │
│  工具层：离线同步 | 定位 | 图片压缩 | SQLite              │
├───────────────────────────────────────────────────────────┤
│                    网络层 (HTTP/HTTPS)                     │
├──────────────┬──────────────┬─────────────────────────────┤
│  Java 后端   │  Python AI   │  GeoServer                  │
│  (port:48080)│  (port:8000) │  (port:8080)                │
│  bio/animal  │  bio-ai-svc  │  WMS/WFS                    │
│  webgis/sys  │  识别/分析    │  空间数据服务                │
└──────────────┴──────────────┴─────────────────────────────┘
              │        MySQL (root/123456)        │
              └───────────────────────────────────┘
```

### 2. 项目结构

```
yudao-ui-biodiversity-mobile/
├── src/
│   ├── pages/                     # 页面
│   │   ├── index/                # 首页仪表盘
│   │   ├── species/              # 物种模块
│   │   │   ├── list.vue         # 物种列表（tab: 植物/动物/真菌）
│   │   │   ├── detail.vue       # 物种详情（形态/分布/图片/视频）
│   │   │   ├── search.vue       # 统一搜索
│   │   │   └── classification.vue # 分类树浏览
│   │   ├── survey/               # 调查模块
│   │   │   ├── tasks.vue        # 调查任务列表
│   │   │   ├── bird-monitor.vue # 鸟类监测表单
│   │   │   ├── mammal-monitor.vue # 兽类监测表单
│   │   │   ├── observation.vue  # 通用野外观测
│   │   │   ├── camera.vue       # 拍照识别
│   │   │   └── track.vue        # GPS 轨迹
│   │   ├── map/                  # 地图模块
│   │   │   ├── index.vue        # 地图主页
│   │   │   ├── layers.vue       # 图层管理
│   │   │   └── nearby.vue       # 附近物种
│   │   ├── contribution/         # 贡献模块
│   │   │   ├── add.vue          # 提交贡献
│   │   │   ├── my-list.vue      # 我的贡献
│   │   │   └── review.vue       # 审核（审核员）
│   │   ├── statistics/           # 统计模块
│   │   │   └── index.vue        # 统计仪表盘
│   │   └── user/                 # 用户模块
│   │       ├── login.vue        # 登录（含租户选择）
│   │       ├── profile.vue      # 个人资料
│   │       ├── records.vue      # 我的记录
│   │       └── settings.vue     # 设置
│   ├── components/               # 公共组件
│   │   ├── species-card/        # 物种卡片
│   │   ├── photo-uploader/      # 照片上传（支持多张、压缩）
│   │   ├── map-viewer/          # 地图查看器
│   │   ├── chart/               # 图表组件
│   │   ├── offline-badge/       # 离线状态提示
│   │   └── review-card/         # 审核卡片
│   ├── api/                      # API 接口（按后端模块组织）
│   │   ├── bio/
│   │   │   ├── species.ts      # 植物/动物/真菌 API
│   │   │   ├── classification.ts # 分类 API
│   │   │   ├── search.ts       # 搜索 API
│   │   │   ├── statistics.ts   # 统计 API
│   │   │   └── contribution.ts # 贡献 API
│   │   ├── animal/
│   │   │   ├── bird-monitor.ts # 鸟类监测 API
│   │   │   ├── mammal-monitor.ts # 兽类监测 API
│   │   │   └── statistics.ts   # 动物统计 API
│   │   ├── webgis/
│   │   │   ├── layer.ts        # 图层 API
│   │   │   ├── geoserver.ts    # GeoServer 代理
│   │   │   ├── geocode.ts      # 地理编码
│   │   │   ├── map-setting.ts  # 地图设置
│   │   │   └── statistics.ts   # WebGIS 统计
│   │   ├── ai/
│   │   │   └── species-identify.ts # AI 识别 API
│   │   ├── system/
│   │   │   ├── auth.ts         # 登录/登出
│   │   │   ├── user.ts         # 用户信息
│   │   │   └── tenant.ts       # 租户
│   │   └── infra/
│   │       └── file.ts         # 文件上传
│   ├── store/                    # Pinia 状态管理
│   │   ├── modules/
│   │   │   ├── user.ts         # 用户状态 + token + tenant
│   │   │   ├── species.ts      # 物种缓存
│   │   │   ├── survey.ts       # 调查任务状态
│   │   │   ├── map.ts          # 地图状态（图层可见性、中心点）
│   │   │   ├── contribution.ts # 贡献状态
│   │   │   └── offline.ts      # 离线队列状态
│   │   └── index.ts
│   ├── utils/                    # 工具函数
│   │   ├── request.ts          # HTTP 请求封装（tenant-id + token）
│   │   ├── auth.ts             # 认证工具
│   │   ├── location.ts         # GPS 定位封装
│   │   ├── storage.ts          # 本地存储封装
│   │   ├── offline-sync.ts     # 离线同步管理器
│   │   ├── offline-map.ts      # 离线地图瓦片管理
│   │   ├── image-compress.ts   # 图片压缩
│   │   ├── permission.ts       # 权限工具
│   │   └── constants.ts        # 常量定义
│   ├── static/                   # 静态资源
│   │   ├── images/
│   │   ├── icons/
│   │   └── markers/            # 地图标记图标
│   ├── uni_modules/              # uni-app 插件
│   ├── App.vue
│   ├── main.ts
│   ├── manifest.json             # 应用配置
│   └── pages.json                # 页面路由配置
├── .env.development              # 开发环境（API: localhost:48080）
├── .env.production               # 生产环境
├── tsconfig.json
├── package.json
└── README.md
```

### 3. 技术选型

| 类别 | 技术 | 说明 |
|------|------|------|
| **框架** | uni-app (Vue 3) | 跨平台开发框架 |
| **语言** | TypeScript | 类型安全 |
| **UI库** | uView UI 3.0 | uni-app 专用 UI 组件库 |
| **状态管理** | Pinia | Vue 3 官方推荐 |
| **地图** | 高德地图/腾讯地图 | 原生地图组件（通过 uni-app map） |
| **WMS 叠加** | 后端代理 | 通过 `/webgis/geoserver/wms` 获取瓦片叠加 |
| **图表** | uCharts | uni-app 专用图表库 |
| **HTTP** | uni.request (封装) | 自动注入 tenant-id、Authorization |
| **本地存储** | uni.storage + SQLite | 配置用 storage，离线数据用 SQLite |
| **图片压缩** | uni.compressImage | 拍照后自动压缩 |
| **AI 识别** | bio-ai-service (FastAPI) | Plant.id + iNaturalist 混合架构 |

### 4. 请求封装核心

```typescript
// utils/request.ts
import { useUserStore } from '@/store/modules/user'

const BASE_URL = import.meta.env.VITE_API_BASE_URL // e.g., http://localhost:48080/admin-api

export function request<T>(options: RequestOptions): Promise<T> {
  const userStore = useUserStore()
  
  return new Promise((resolve, reject) => {
    uni.request({
      url: BASE_URL + options.url,
      method: options.method || 'GET',
      data: options.data,
      header: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${userStore.token}`,
        'tenant-id': userStore.tenantId || '1',  // 多租户支持
        ...options.header
      },
      success: (res) => {
        const data = res.data as CommonResult<T>
        if (data.code === 0) {
          resolve(data.data)
        } else if (data.code === 401) {
          userStore.logout()
          uni.reLaunch({ url: '/pages/user/login' })
          reject(new Error('未授权'))
        } else {
          uni.showToast({ title: data.msg || '请求失败', icon: 'none' })
          reject(new Error(data.msg))
        }
      },
      fail: (err) => {
        if (!isNetworkAvailable()) {
          offlineQueue.add(options)
        }
        reject(err)
      }
    })
  })
}
```

### 5. 离线同步核心

```typescript
// utils/offline-sync.ts
class OfflineSyncManager {
  private db: any // plus.sqlite
  
  async init() {
    this.db = plus.sqlite.openDatabase({ name: 'biodiversity', path: '_doc/biodiversity.db' })
    await this.createTables()
    this.watchNetworkStatus()
  }
  
  private async createTables() {
    await this.db.executeSql(`
      CREATE TABLE IF NOT EXISTS offline_observations (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        data TEXT NOT NULL,
        photos TEXT,
        sync_status TEXT DEFAULT 'pending',
        retry_count INTEGER DEFAULT 0,
        created_at DATETIME DEFAULT CURRENT_TIMESTAMP
      )
    `)
  }
  
  async saveOfflineObservation(observation: FieldObservation, localPhotoPaths: string[]) {
    await this.db.executeSql(
      'INSERT INTO offline_observations (data, photos) VALUES (?, ?)',
      [JSON.stringify(observation), JSON.stringify(localPhotoPaths)]
    )
    uni.showToast({ title: '已保存离线记录', icon: 'success' })
  }
  
  async syncAll() {
    const records = await this.db.selectSql(
      "SELECT * FROM offline_observations WHERE sync_status IN ('pending', 'failed') AND retry_count < 3"
    )
    for (const record of records) {
      try {
        await this.db.executeSql(
          "UPDATE offline_observations SET sync_status = 'syncing' WHERE id = ?", [record.id]
        )
        const photos = JSON.parse(record.photos)
        const uploadedUrls = await Promise.all(photos.map(uploadImage))
        const observation = JSON.parse(record.data)
        observation.imageUrls = uploadedUrls
        await createObservationApi(observation)
        await this.db.executeSql(
          "UPDATE offline_observations SET sync_status = 'synced' WHERE id = ?", [record.id]
        )
      } catch (error) {
        await this.db.executeSql(
          "UPDATE offline_observations SET sync_status = 'failed', retry_count = retry_count + 1 WHERE id = ?",
          [record.id]
        )
      }
    }
  }
  
  watchNetworkStatus() {
    uni.onNetworkStatusChange((res) => {
      if (res.isConnected) { this.syncAll() }
    })
  }
}

export const offlineSync = new OfflineSyncManager()
```

---

## 📋 开发计划

### Phase 1: 基础框架搭建 (2周)

**Week 1**
- [ ] 初始化 uni-app 项目，配置 TypeScript + ESLint
- [ ] 集成 uView UI 3.0 组件库
- [ ] 搭建项目目录结构（按上述规范）
- [ ] 配置多环境（`.env.development` → `localhost:48080`）
- [ ] 封装 HTTP 请求工具（支持 `tenant-id`、`Authorization`）

**Week 2**
- [ ] 实现登录页面（含租户选择，对接 `/system/auth/login`）
- [ ] 实现 token 管理和自动刷新
- [ ] 实现底部 TabBar 导航（首页、物种、调查、地图、我的）
- [ ] 实现首页仪表盘骨架（对接 `/bio/statistics/overview`、`/bio/statistics/recent-species`）
- [ ] 初始化 SQLite 离线数据库

**交付物**：可运行的项目框架、登录功能、首页骨架

---

### Phase 2: 物种模块开发 (3周)

**Week 3**
- [ ] 物种列表页面（Tab 切换：植物/动物/真菌）
  - 对接 `/bio/species/plants/page`、`animals/page`、`fungi/page`
  - 下拉刷新、上拉加载更多
  - 物种卡片组件（缩略图、中文名、拉丁名、保护等级标签）
- [ ] 统一搜索页面（对接 `/bio/search/unified` + `/bio/search/quick`）

**Week 4**
- [ ] 物种详情页面
  - 基本信息：中文名、拉丁名、别名、形态特征、栖息地
  - 分类层级：门→纲→目→科→属（对接 classification）
  - 图片画廊：群落/叶/根/茎/花/果/全株（植物）；外观/头部/身体/栖息地/四肢/尾部（动物）
  - 保护等级、濒危等级
  - 分布描述
- [ ] 分类树浏览（对接 `/bio/classification/tree`）

**Week 5**
- [ ] 高级筛选功能（保护等级、濒危等级、分类层级级联筛选）
- [ ] 收藏功能（本地 + 服务端同步）
- [ ] 离线缓存机制（Pinia + uni.storage 缓存24小时）
- [ ] 图片预览和缩放

**交付物**：完整的物种浏览、搜索、分类导航、离线缓存

---

### Phase 3: 拍照识别与记录 (3周)

**Week 6**
- [ ] 相机调用和照片上传（`uni.chooseImage` + `uni.compressImage`）
- [ ] GPS 定位获取（`uni.getLocation` 含海拔）
- [ ] 文件上传封装（`uni.uploadFile` → `/infra/file/upload`）
- [ ] 手动创建物种观测记录（选择物种 + 填写观测信息）

**Week 7**
- [ ] AI 物种识别集成
  - 对接 bio-ai-service `/ai-api/v1/species/identify`
  - 识别结果展示：Top-3 候选、置信度、可替代物种
  - 用户确认/修正流程
- [ ] 记录列表和详情（我的观测记录）

**Week 8**
- [ ] 用户贡献系统
  - "添加到物种数据库"按钮
  - 贡献表单（照片 + GPS + 物候期 + 备注）
  - 对接 `/bio/contribution/submit`
  - 我的贡献列表和状态追踪
- [ ] 批量上传和离线同步（`OfflineSyncManager`）

**交付物**：拍照记录、AI 识别、用户贡献、离线同步

---

### Phase 4: 野外调查模块 (3周)

**Week 9**
- [ ] 调查任务列表页面
- [ ] 鸟类监测表单
  - 主表：日期、观测者、地点、经纬度、天气、温度、观测方法
  - 子表：样点/样线调查细节（物种、数量、行为）
  - 对接 `/animal/bird-monitor/create`

**Week 10**
- [ ] 兽类监测表单
  - 主表 + 物种明细子表
  - 对接 `/animal/mammal-monitor/create`
- [ ] 通用野外观测记录（植物/真菌/通用）
- [ ] GPS 轨迹记录功能

**Week 11**
- [ ] 自定义调查表单（可配置字段）
- [ ] 调查数据离线暂存 + 同步
- [ ] 调查数据导出功能

**交付物**：鸟类/兽类监测、通用观测记录、GPS 轨迹、离线调查

---

### Phase 5: 地图模块 (2周)

**Week 12**
- [ ] 集成高德/腾讯原生地图组件
- [ ] 加载默认地图设置（对接 `/webgis/map-setting/default`）
- [ ] 物种分布点展示（markers + 聚合）
- [ ] 附近物种查询（基于当前位置 + 半径）
- [ ] 图层控制面板（显/隐、透明度）

**Week 13**
- [ ] WMS 图层叠加（通过后端代理获取瓦片）
- [ ] 空间查询功能（框选区域查询物种）
- [ ] 热力图展示
- [ ] 逆地理编码（对接 `/webgis/geocode/reverse`）

**交付物**：地图查看、分布可视化、图层叠加、空间查询

---

### Phase 6: 统计与用户中心 (2周)

**Week 14**
- [ ] 个人统计页面
- [ ] 物种统计图表（保护等级饼图、分类柱状图）
- [ ] 媒体统计（对接 `/bio/statistics/media-overview`）
- [ ] 监测统计（对接 `/animal/statistics/overview`）

**Week 15**
- [ ] 用户资料编辑
- [ ] 设置中心（缓存管理、离线设置、主题切换）
- [ ] 版本更新检查
- [ ] 帮助文档

**交付物**：统计分析功能、用户中心完善

---

### Phase 7: 测试与优化 (2周)

**Week 16**
- [ ] 功能测试
- [ ] 性能优化（列表虚拟滚动、图片懒加载）
- [ ] 兼容性测试（iOS/Android）
- [ ] Bug修复

**Week 17**
- [ ] 用户体验优化
- [ ] 界面美化
- [ ] 多租户测试（不同租户数据隔离验证）
- [ ] 发布准备（打包、签名、商店上架材料）

**交付物**：测试报告、优化后的应用、用户手册

---

## 🔌 后端 API 需求汇总

### 需要新增的 API

| API 路径 | 方法 | 归属模块 | 描述 |
|----------|------|----------|------|
| `/bio/species/*/app-page` | GET | bio | 移动端优化分页（精简字段、缩略图） |
| `/bio/species/favorites/add` | POST | bio | 添加收藏 |
| `/bio/species/favorites/list` | GET | bio | 收藏列表 |
| `/bio/species/favorites/remove` | DELETE | bio | 取消收藏 |
| `/bio/observation/create` | POST | bio | 创建野外观测记录 |
| `/bio/observation/batch-sync` | POST | bio | 批量同步离线记录 |
| `/bio/contribution/submit` | POST | bio | 提交用户贡献 |
| `/bio/contribution/my-contributions` | GET | bio | 我的贡献列表 |
| `/bio/contribution/review/queue` | GET | bio | 审核队列 |
| `/bio/contribution/review/submit-review` | POST | bio | 提交审核意见 |
| `/bio/user-reputation/my-stats` | GET | bio | 信誉统计 |
| `/bio/survey/task/page` | GET | bio | 调查任务分页 |
| `/bio/survey/task/create` | POST | bio | 创建调查任务 |
| `/bio/survey/task/update-status` | PUT | bio | 更新任务状态 |
| `/bio/survey/track/upload` | POST | bio | 上传 GPS 轨迹 |
| `/webgis/mobile/layers` | GET | webgis | 移动端图层配置 |
| `/webgis/mobile/wms` | GET | webgis | 移动端 WMS 代理 |
| `/bio/mobile/map/species-distribution` | GET | bio | 物种分布点 GeoJSON |
| `/bio/mobile/map/nearby-species` | GET | bio | 附近物种查询 |
| `/ai-api/v1/species/identify` | POST | bio-ai-service | AI 物种识别 |

### 需要优化的已有 API

| API | 优化内容 |
|-----|----------|
| `/bio/species/*/page` | 添加移动端精简模式参数 `?fields=mini` |
| `/bio/species/*/get` | 添加 `include` 参数选择性返回图片/分类/分布 |
| `/infra/file/upload` | 支持移动端图片压缩选项和批量上传 |
| `/animal/bird-monitor/create` | 支持含子表的一次性创建（减少请求数） |

---

## 📱 UI/UX 设计规范

### 1. 设计原则

- **简洁高效**：野外使用场景，操作简单快捷
- **视觉清晰**：户外强光下可读性强
- **离线优先**：支持无网络环境使用，状态清晰提示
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

// 保护等级色彩
$protection-national-1: #dc2626;   // 国家一级 - 红色
$protection-national-2: #ea580c;   // 国家二级 - 橙色
$protection-provincial: #ca8a04;   // 省级 - 黄色
$protection-none: #6b7280;         // 无保护 - 灰色
```

### 3. 页面布局

- **底部导航**：首页、物种、调查、地图、我的（5个 Tab）
- **顶部导航**：标题、搜索、操作按钮
- **卡片式设计**：物种列表、记录列表使用卡片
- **大按钮**：野外操作使用大尺寸按钮（>44px 点击区域）
- **离线提示**：顶部悬浮离线状态条

### 4. 图标系统

使用 **uni-icons** + 自定义 iconfont（物种分类图标：植物/动物/真菌/鸟类/兽类）

---

## 🔒 安全与权限

### 1. 数据安全

- Token 本地加密存储（`uni.setStorageSync` + AES 加密）
- 所有请求 HTTPS 加密传输
- 敏感数据（GPS 坐标）不在日志中暴露
- 照片 EXIF 信息可选保留/清除

### 2. 系统权限

| 权限 | 说明 | 必需 |
|------|------|------|
| **相机** | 拍照功能 | ✅ |
| **位置** | GPS 定位 | ✅ |
| **存储** | 照片保存和离线数据 | ✅ |
| **网络** | 数据同步 | ✅ |
| **通知** | 审核结果推送 | ❌ 可选 |

### 3. 多租户支持

- 登录时选择/输入租户名称
- 通过 `/system/tenant/get-id-by-name` 获取 `tenant-id`
- 所有请求头自动携带 `tenant-id`
- 数据隔离由后端 `BaseDO.tenantId` + MyBatis 拦截器保证

### 4. 角色权限

| 角色 | 权限 |
|------|------|
| **普通用户** | 浏览物种、搜索、拍照记录、查看统计 |
| **调查员** | 普通用户 + 创建调查任务、提交监测记录 |
| **审核员** | 调查员 + 审核用户贡献 |
| **管理员** | 全部权限 |

---

## 📊 性能优化

### 1. 图片优化

- 拍照后自动压缩至 **1920px 长边**、**80% 质量**
- 列表使用 **缩略图**（200x200），详情加载原图
- 图片懒加载（`<image lazy-load>`）
- 本地图片缓存（LRU，最大 200MB）

### 2. 数据缓存

- 物种列表缓存（24 小时，Pinia + uni.storage）
- 分类树缓存（7 天）
- 图片本地缓存（LRU 策略）
- 离线地图瓦片（SQLite，按区域下载）

### 3. 网络优化

- 请求防抖和节流
- 分页加载（每页 20 条）
- 批量上传（离线记录批量同步）
- 断点续传（大文件上传）
- 弱网检测 + 自动降级

### 4. 渲染优化

- 虚拟列表（长列表使用 `<recycle-view>`）
- 地图标记聚合（>100 个标记自动聚合）
- 骨架屏加载

---

## 🧪 测试计划

### 1. 单元测试

- API 接口调用测试
- 工具函数测试（离线同步、图片压缩、定位）
- Pinia Store 测试

### 2. 集成测试

- 登录 → 浏览物种 → 查看详情 全流程
- 拍照 → AI 识别 → 确认 → 创建记录 全流程
- 离线记录 → 联网同步 全流程
- 用户贡献 → 审核 全流程

### 3. 兼容性测试

| 平台 | 最低版本 |
|------|----------|
| iOS | 12.0+ |
| Android | 6.0+ (API 23) |
| 微信小程序 | 基础库 2.15.0+ |
| H5 | Chrome 80+ / Safari 13+ |

### 4. 性能指标

| 指标 | 目标 |
|------|------|
| 应用启动时间 | < 3 秒 |
| 列表滚动 | 60fps |
| 照片上传（单张 2MB） | < 5 秒 |
| AI 识别响应 | < 3 秒 |
| 地图加载 | < 2 秒 |
| 安装包大小 | < 50MB |
| 崩溃率 | < 0.5% |

---

## 📦 发布与部署

### 1. 应用商店发布

- **iOS**：App Store
- **Android**：应用宝、华为应用市场、小米应用商店
- **微信小程序**：微信公众平台

### 2. 版本管理

- 语义化版本号（v1.0.0）
- 版本更新日志
- 热更新支持（uni-app wgt 包）

### 3. 监控与反馈

- 集成错误监控（Sentry / uni 统计）
- 用户反馈入口
- 性能监控（API 响应时间、崩溃日志）

---

## 💰 成本估算

| 项目 | 成本 | 说明 |
|------|------|------|
| **开发人员** | 2人 × 4个月 | 前端开发工程师 |
| **后端 API** | 1人 × 2个月 | 新增移动端 API |
| **UI 设计** | 1人 × 2周 | UI/UX 设计师 |
| **测试** | 1人 × 2周 | QA 测试工程师 |
| **地图服务** | ¥0-1000/月 | 高德/腾讯地图 API |
| **AI 识别** | ¥0-2000/月 | Plant.id / iNaturalist API |
| **应用商店** | ¥688 | iOS 开发者账号 |

---

## 📚 参考资料

- [uni-app 官方文档](https://uniapp.dcloud.net.cn/)
- [uView UI 文档](https://www.uviewui.com/)
- [Vue 3 文档](https://cn.vuejs.org/)
- [高德地图 uni-app 插件](https://lbs.amap.com/api/uni-app/summary)
- [腾讯地图 uni-app 插件](https://lbs.qq.com/mobile/uniApp/uniAppGuide/uniAppStart)
- [Plant.id API 文档](https://plant.id/docs)
- [iNaturalist API 文档](https://api.inaturalist.org/v1/docs/)

### 类似应用参考

- **iNaturalist**：全球物种观测平台（社区贡献 + AI 识别）
- **中国观鸟记录中心**：鸟类监测与记录
- **花伴侣**：植物 AI 识别
- **eBird**：鸟类监测数据收集

---

## 🎯 成功指标

### 功能指标

- ✅ 支持 3 大物种类别（植物、动物、真菌）
- ✅ 对接鸟类监测和兽类监测
- ✅ AI 识别准确率 > 80%
- ✅ 离线功能可用性 > 95%
- ✅ 地图加载速度 < 2 秒
- ✅ 用户贡献审核流程完整

### 用户指标

- 📱 日活用户 > 100
- 📸 日均记录数 > 500
- ⭐ 应用商店评分 > 4.5
- 📊 用户留存率（30天）> 60%

### 技术指标

- ⚡ 应用启动时间 < 3 秒
- 🐛 崩溃率 < 0.5%
- 📦 安装包大小 < 50MB
- 🔋 电池消耗 < 5%/小时

---

## 📝 总结

本开发计划基于对现有后端系统（`yudao-module-bio`、`yudao-module-animal`、`yudao-module-webgis`、`bio-ai-service`）的全面审查制定，确保移动端与管理后台共享同一数据源和业务逻辑。

**核心优势**：
1. **复用已有后端**：70%+ 的 API 已存在，仅需少量移动端优化 API
2. **跨平台**：一套代码支持 iOS、Android、小程序
3. **离线优先**：野外无网络环境可正常使用，联网自动同步
4. **AI 赋能**：智能物种识别（Plant.id + iNaturalist 混合架构）
5. **WebGIS 集成**：复用 GeoServer 代理，支持图层叠加和空间查询
6. **数据贡献**：用户可贡献观测数据，三级审核保障质量
7. **多租户**：完整支持系统多租户架构

**预计开发周期**：**17 周（约 4 个月）**

**建议优先级**：
- **P0（必须）**：物种列表、拍照记录、GPS 定位、地图查看、鸟类/兽类监测
- **P1（重要）**：AI 识别、用户贡献、离线同步、统计分析、收藏
- **P2（可选）**：团队协作、离线地图、导航功能、信誉系统

---

**文档版本**：v2.0（refined）  
**创建日期**：2025-02-03  
**更新日期**：2025-02-04  
**状态**：待评审
