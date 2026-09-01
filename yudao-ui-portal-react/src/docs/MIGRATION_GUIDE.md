# 后端迁移指南

## 🎯 一句话总结
**当前使用静态数据，将来只需修改 `/services` 配置，组件代码完全不用改！**

---

## 📊 当前状态 vs 未来状态

### 现在：静态数据
```typescript
// Component.tsx
import { useAllNews } from "./hooks/useNews";

const { news } = useAllNews(); // 返回静态数据
```

### 将来：真实API
```typescript
// 1. 只需修改一个文件：services/config.ts
export const USE_MOCK_DATA = false; // 改这里！
export const API_BASE_URL = "https://api.your-domain.com";

// 2. 组件代码完全不用改
const { news } = useAllNews(); // 自动调用API！
```

---

## 🚀 3步完成迁移

### 步骤1：后端准备API（后端团队）

需要创建以下端点，返回格式参考 `/types/index.ts`：

```
GET  /api/news              - 获取所有新闻
GET  /api/news/:id          - 获取新闻详情
GET  /api/news?page=1&pageSize=6  - 分页
GET  /api/news/search?q=xxx       - 搜索

GET  /api/species           - 获取所有物种
GET  /api/species/:category - 按分类获取
GET  /api/species/:category?page=1 - 分页
```

### 步骤2：修改前端配置（5分钟）

```typescript
// services/config.ts
export const USE_MOCK_DATA = false;  // ← 只改这里
export const API_BASE_URL = "https://your-api.com/api";
```

### 步骤3：测试（完成！）

所有组件会自动从API获取数据，无需修改任何组件代码。

---

## 📋 后端API规范

### 新闻API返回格式

```json
// GET /api/news
[
  {
    "id": "1",
    "title": "新闻标题",
    "date": "2025年10月25日",
    "category": "保护工作",
    "author": "作者",
    "excerpt": "摘要",
    "image": "https://...",
    "content": ["段落1", "段落2"]
  }
]

// GET /api/news/:id
{
  "id": "1",
  "title": "新闻标题",
  ...
}

// GET /api/news?page=1&pageSize=6
{
  "news": [...],
  "total": 100,
  "hasMore": true
}
```

### 物种API返回格式

```json
// GET /api/species
{
  "birds": [...],
  "mammals": [...],
  "plants": [...],
  "insects": [...],
  "amphibians": [...]
}

// GET /api/species/birds
[
  {
    "name": "大角鸮",
    "scientificName": "Bubo virginianus",
    "image": "https://...",
    "status": "Common",
    "habitat": "森林、林地",
    "population": "约50只个体",
    "category": "鸟类",
    "description": "...",
    "characteristics": [...],
    "diet": "...",
    "lifespan": "...",
    "conservationStatus": "...",
    "threats": [...],
    "funFacts": [...]
  }
]
```

### 类型定义参考

完整类型定义见 `/types/index.ts`

---

## 🔧 渐进式迁移

不用一次性迁移所有功能，可以分阶段：

### 阶段1：只迁移新闻
```typescript
// services/newsService.ts
export const getAllNews = async () => {
  // 已经支持API，只需修改config
  const response = await fetch(API_BASE_URL + "/news");
  return response.json();
};
```

### 阶段2：迁移物种数据
```typescript
// 同理，已经准备好
```

### 阶段3：添加用户认证
```typescript
// services/config.ts
export const API_CONFIG = {
  headers: {
    "Authorization": `Bearer ${getToken()}`
  }
};
```

### 阶段4：添加后台管理
```typescript
// 新增管理API
export const createNews = async (news: NewsArticle) => {
  const response = await fetch(API_BASE_URL + "/news", {
    method: "POST",
    body: JSON.stringify(news)
  });
  return response.json();
};
```

---

## ⚡ 高级功能（可选）

### 缓存策略
```typescript
// services/newsService.ts
const cache = new Map();

export const getAllNews = async () => {
  if (cache.has('all-news')) {
    return cache.get('all-news');
  }
  
  const data = await fetch(...);
  cache.set('all-news', data);
  return data;
};
```

### 错误处理
```typescript
// services/newsService.ts
export const getAllNews = async () => {
  try {
    const response = await fetch(...);
    if (!response.ok) {
      throw new Error(`HTTP ${response.status}`);
    }
    return response.json();
  } catch (error) {
    console.error('Failed to fetch news:', error);
    // 可以返回缓存数据或空数组
    return [];
  }
};
```

### 加载状态
```typescript
// hooks 已经内置了 loading 和 error 状态
const { news, loading, error } = useAllNews();

if (loading) return <Spinner />;
if (error) return <ErrorMessage error={error} />;
```

---

## 📞 需要帮助？

1. 查看 `/docs/ARCHITECTURE.md` 了解完整架构
2. 查看 `/types/index.ts` 了解数据类型
3. 查看 `/services/*.ts` 了解服务层实现
4. 查看 `/hooks/*.ts` 了解如何在组件中使用

---

## ✅ 检查清单

迁移前确认：

- [ ] 后端API已部署并测试
- [ ] API返回格式符合 `/types/index.ts` 定义
- [ ] 修改了 `services/config.ts` 中的 `USE_MOCK_DATA` 和 `API_BASE_URL`
- [ ] 测试了关键页面功能
- [ ] 配置了错误处理和日志
- [ ] （可选）配置了用户认证

完成这些步骤后，网站将自动从后端API获取数据！🎉
