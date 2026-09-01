# 项目架构说明

## 📁 目录结构

```
/src
  /data/              # 静态数据（临时，将来迁移到后端）
    newsData.ts       # 新闻数据
    speciesData.ts    # 物种数据（需完善）
    heroImages.ts     # 轮播图片
  
  /types/             # TypeScript 类型定义
    index.ts          # 所有类型定义
  
  /services/          # 数据服务层（关键！）
    config.ts         # API配置
    newsService.ts    # 新闻服务
    speciesService.ts # 物种服务
  
  /hooks/             # 自定义 React Hooks
    useNews.ts        # 新闻数据 hooks
    useSpecies.ts     # 物种数据 hooks
  
  /components/        # UI 组件
    /ui/              # shadcn/ui 组件
    /pages/           # 页面组件（待创建）
    其他组件...
  
  App.tsx             # 主应用组件
```

## 🎯 架构设计理念

### 1. **分层架构**
```
UI 层 (Components)
    ↓
Hooks 层 (useNews, useSpecies)
    ↓
Service 层 (newsService, speciesService)
    ↓
Data 层 (静态数据 / API)
```

### 2. **当前实现（静态数据）**

```typescript
// services/newsService.ts
export const getAllNews = async (): Promise<NewsArticle[]> => {
  if (USE_MOCK_DATA) {
    return newsArticles; // 返回静态数据
  }
  
  // 真实API（暂未使用）
  const response = await fetch(API_BASE_URL + "/news");
  return response.json();
};
```

### 3. **未来迁移（后端API）**

迁移时只需修改 `/services` 层，其他代码无需改动！

```typescript
// 第一步：修改 services/config.ts
export const USE_MOCK_DATA = false; // 改为 false
export const API_BASE_URL = "https://your-api.com/api";

// 第二步：服务层会自动调用真实API
// 组件代码完全不用改！
```

## 🚀 使用示例

### 在组件中使用 Hooks

```typescript
// 获取新闻列表
import { useAllNews } from "./hooks/useNews";

function NewsPage() {
  const { news, loading, error } = useAllNews();
  
  if (loading) return <div>加载中...</div>;
  if (error) return <div>错误: {error}</div>;
  
  return (
    <div>
      {news.map(article => (
        <NewsCard key={article.id} {...article} />
      ))}
    </div>
  );
}
```

### 直接使用 Service（高级用法）

```typescript
import * as newsService from "./services/newsService";

// 在事件处理中使用
const handleSearch = async (query: string) => {
  const results = await newsService.searchNews(query);
  setSearchResults(results);
};
```

## 📋 迁移到后端的步骤

### 阶段1：准备后端API（你的后端团队做）

1. 创建API端点：
   - `GET /api/news` - 获取新闻列表
   - `GET /api/news/:id` - 获取新闻详情
   - `GET /api/species` - 获取物种列表
   - `GET /api/species/:category` - 按分类获取物种

2. API返回数据格式需匹配 `/types/index.ts` 中的类型定义

### 阶段2：修改前端配置（只需5分钟！）

```typescript
// 1. 修改 services/config.ts
export const USE_MOCK_DATA = false;
export const API_BASE_URL = "https://your-api.com/api";

// 2. 删除 /data 文件夹（可选）

// 3. 完成！所有组件会自动调用API
```

### 阶段3：添加认证（如需要）

```typescript
// services/config.ts
export const API_CONFIG = {
  timeout: 10000,
  headers: {
    "Content-Type": "application/json",
    "Authorization": `Bearer ${getAuthToken()}`, // 添加认证
  },
};
```

## 🔧 当前待完成工作

1. ✅ 创建了基础架构
2. ✅ 创建了新闻数据服务
3. ⏳ 需完善 `/data/speciesData.ts`（数据太大，需从App.tsx完整提取）
4. ⏳ 需更新 App.tsx 使用新的服务层
5. ⏳ 可选：创建页面组件（HomePage, SpeciesPage等）

## 💡 优势

1. **无缝迁移**：只需修改配置，无需改动组件代码
2. **类型安全**：TypeScript确保前后端数据格式一致
3. **易于测试**：可以轻松切换模拟/真实数据
4. **渐进式**：可以逐步迁移部分功能到API
5. **专业标准**：符合现代前端工程实践

## 📝 代码规范

### Service 层
- 所有异步函数返回 Promise
- 统一错误处理
- 添加注释说明将来如何替换

### Hooks 层  
- 返回 `{ data, loading, error }` 统一格式
- 使用 useEffect 自动获取数据
- 处理边界情况（null/undefined）

### 组件层
- 只关注UI渲染
- 不直接导入静态数据
- 通过 hooks 获取数据
