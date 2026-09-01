# Admin Home Page Redesign Plan - Biodiversity Dashboard

> **Version**: 1.0 | **Created**: 2025-12-06 | **Status**: Planning

## 1. Overview

Transform the admin dashboard into a **Nature Reserve Biodiversity Information Center** with:
- Species database statistics (Plants, Animals, Fungi)
- Plant monitoring activities  
- Animal monitoring (Coming Soon)
- WebGIS layer/map statistics
- Webpage visit statistics

---

## 2. Available APIs

### Bio Module
- `/bio/species/plants/page` - Plant species
- `/bio/species/animals/page` - Animal species
- `/bio/species/fungi/page` - Fungi species

### Plant Monitoring
- `/plant/site/page` - Monitoring sites
- `/plant/quadrat/page` - Sample quadrats
- `/plant/monitor-record/page` - Monitoring records (type=1/2/3)

### WebGIS Module
- `/webgis/layer/list` - GIS layers
- `/webgis/datasource/list` - Data sources
- `/webgis/map-setting/page` - Map configurations

### Visit Statistics
- `/infra/api-access-log/page` - API access logs

---

## 3. Proposed Layout

### Section 1: Header
- Welcome message with nature theme
- Stats cards: Plants | Animals | Fungi | Sites

### Section 2: Main Content (Left 60%)
- **Species Distribution**: Pie chart (plants/animals/fungi)
- **Protection Levels**: Bar chart by protection level
- **Recent Species**: 6 latest species cards

### Section 3: Sidebar (Right 40%)
- **Quick Access**: Links to modules
- **WebGIS Stats**: Layers, datasources, map configs
- **Monitoring Activity**: Recent records timeline

### Section 4: Bottom Row
- **Monthly Trend**: Monitoring records by month
- **Visit Stats**: API access by module (pie chart)
- **Weekly Activity**: User activity by day
- **Announcements**: System notices

---

## 4. New Backend APIs Required

### 4.1 Bio Statistics API
```
GET /admin-api/bio/statistics/overview
Response: { plantCount, animalCount, fungiCount, totalSpecies }

GET /admin-api/bio/statistics/protection-levels
Response: { levels: [{ level: "国家一级保护", count: 12 }, ...] }

GET /admin-api/bio/statistics/recent-species?limit=6
Response: { species: [{ id, name, latinName, type, protectionLevel, imageUrl }] }
```

### 4.2 Plant Statistics API
```
GET /admin-api/plant/statistics/overview
Response: { siteCount, quadratCount, treeRecordCount, shrubRecordCount, herbRecordCount }

GET /admin-api/plant/statistics/monthly-trend?months=12
Response: { months: [...], treeRecords: [...], shrubRecords: [...], herbRecords: [...] }

GET /admin-api/plant/statistics/recent-activities?limit=10
Response: { activities: [{ siteName, type, monitorTime, creatorName }] }
```

### 4.3 WebGIS Statistics API
```
GET /admin-api/webgis/statistics/overview
Response: { layerCount, datasourceCount, mapConfigCount }
```

### 4.4 Visit Statistics API
```
GET /admin-api/infra/statistics/api-access-summary
Response: { 
  byModule: [{ module: "bio", count: 1000 }, { module: "webgis", count: 500 }],
  byDay: [{ day: "Monday", count: 200 }, ...]
}
```

---

## 5. Implementation Steps

| Step | Task | Scope | Priority |
|------|------|-------|----------|
| **1** | Create Bio Statistics Controller & Service | Backend | High |
| **2** | Create Plant Statistics Controller & Service | Backend | High |
| **3** | Create WebGIS Statistics Controller & Service | Backend | High |
| **4** | Create Visit Statistics Controller & Service | Backend | Medium |
| **5** | Create frontend API service `api/home/biodiversity.ts` | Frontend | High |
| **6** | Define TypeScript types for dashboard data | Frontend | High |
| **7** | Update `Home/Index.vue` template structure | Frontend | High |
| **8** | Create ECharts configurations for biodiversity charts | Frontend | High |
| **9** | Implement statistics cards with animated counters | Frontend | High |
| **10** | Implement species distribution pie chart | Frontend | High |
| **11** | Implement protection level bar chart | Frontend | High |
| **12** | Implement recent species card grid | Frontend | Medium |
| **13** | Implement quick access panel | Frontend | Medium |
| **14** | Implement WebGIS statistics card | Frontend | Medium |
| **15** | Implement monitoring activity timeline | Frontend | Medium |
| **16** | Implement monthly trend chart | Frontend | Medium |
| **17** | Implement visit statistics charts | Frontend | Medium |
| **18** | Add mini map preview component | Frontend | Low |
| **19** | Update i18n translations (Chinese labels) | Frontend | Medium |
| **20** | Testing & refinement | Full Stack | High |
| **21** | Update README with modification description | Docs | High |

---

## 6. Technical Notes

1. **Multi-tenancy**: All APIs respect tenant isolation
2. **Animal Monitoring**: Display as "Coming Soon" with development badge
3. **Responsive Design**: Support desktop and tablet layouts
4. **Performance**: Use lazy loading for charts, cache statistics
5. **Existing APIs**: Reuse pagination APIs with `pageSize=1` for counts where possible

---

## 7. File Changes Summary

### Backend (New Files)
- `yudao-module-bio/.../controller/admin/statistics/BioStatisticsController.java`
- `yudao-module-bio/.../service/statistics/BioStatisticsService.java`
- `yudao-module-plant/.../controller/admin/statistics/PlantStatisticsController.java`
- `yudao-module-webgis/.../controller/admin/statistics/WebGISStatisticsController.java`

### Frontend (Modified/New Files)
- `src/api/home/biodiversity.ts` (new)
- `src/views/Home/Index.vue` (modified)
- `src/views/Home/types.ts` (modified)
- `src/views/Home/echarts-data.ts` (modified)
- `src/views/Home/components/` (new components)

---

## 8. Mockup Preview

```
┌─────────────────────────────────────────────────────────────────┐
│  🌿 Welcome to Nature Reserve Biodiversity System               │
│  ┌─────────┬─────────┬─────────┬─────────┐                      │
│  │ Plants  │ Animals │ Fungi   │ Sites   │                      │
│  │  156    │   89    │   45    │   12    │                      │
│  └─────────┴─────────┴─────────┴─────────┘                      │
├─────────────────────────────────────┬───────────────────────────┤
│  Species Distribution [Pie]        │  Quick Access              │
│  • Plants 52% • Animals 31%        │  🗺️ WebGIS Map             │
│  • Fungi 17%                       │  🌲 Tree Monitor           │
│                                    │  🌿 Shrub Monitor          │
│  Protection Levels [Bar]           │  🌱 Herb Monitor           │
│  ████ 国家一级 12                   │  🦁 Animal Monitor 🚧      │
│  ████████ 国家二级 28               ├───────────────────────────┤
│                                    │  WebGIS Stats              │
│  Recent Species [Cards]            │  📍 Layers: 15             │
│  [Plant] [Animal] [Fungi]          │  🗄️ Sources: 3             │
│  [Plant] [Animal] [Plant]          │  🗺️ Maps: 5                │
├─────────────────────────────────────┴───────────────────────────┤
│  Monthly Trend [Chart]  │  Visit Stats [Pie]  │  Announcements  │
└─────────────────────────────────────────────────────────────────┘
```

---

**Ready to proceed with implementation upon confirmation.**
