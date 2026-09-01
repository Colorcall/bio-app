# Portal API 集成指南

## ✅ 已完成的工作

### 1. 后端 Portal API（Spring Boot）
- **模块**: `yudao-module-portal`
- **端口**: `48084`
- **API前缀**: `/admin-api/portal`

#### 可用API端点
```
GET /admin-api/portal/species/featured?limit=N       # 推荐物种（首页展示）
GET /admin-api/portal/species/page                   # 分页查询（支持type/keyword筛选）
GET /admin-api/portal/species/list-by-category       # 按分类查询
GET /admin-api/portal/species/get?id=ID&type=TYPE    # 物种详情
```

#### 示例测试
```bash
# 测试推荐物种
curl "http://localhost:48084/admin-api/portal/species/featured?limit=6" | python3 -m json.tool

# 测试按分类查询（哺乳类）
curl "http://localhost:48084/admin-api/portal/species/list-by-category?category=mammals&pageNo=1&pageSize=3" | python3 -m json.tool

# 测试动物分页
curl "http://localhost:48084/admin-api/portal/species/page?pageNo=1&pageSize=3&type=animal" | python3 -m json.tool
```

### 2. 前端服务层（React + TypeScript）

#### 文件结构
```
src/
├── services/
│   ├── config.ts          # API配置（已更新）
│   └── speciesService.ts  # 物种服务（已重写）
└── types/
    └── species.ts         # 类型定义
```

#### 配置说明

**config.ts** - API基础配置
```typescript
// 自动检测开发/生产环境
// 开发环境: 使用Vite代理 "/admin-api/portal"
// 生产环境: 直接连接 "http://localhost:48084/admin-api/portal"
export const API_BASE_URL = ...
export const USE_MOCK_DATA = false;  // 已禁用mock数据
```

**vite.config.ts** - 代理配置
```typescript
server: {
  port: 3000,
  proxy: {
    '/admin-api/portal': {
      target: 'http://localhost:48084',
      changeOrigin: true,
    }
  }
}
```

#### 服务层API

**speciesService.ts** - 可用方法
```typescript
// 获取推荐物种（首页）
getFeaturedSpecies(limit: number): Promise<Species[]>

// 按分类查询（分页）
getSpeciesByCategory(category, pageNo, pageSize): Promise<{list, total}>

// 获取物种详情
getSpeciesDetail(id, type): Promise<Species>

// 分页查询（支持筛选）
getSpeciesPage(params): Promise<{list, total}>

// 搜索物种
searchSpecies(keyword, pageNo, pageSize): Promise<{list, total}>

// 获取所有分类的物种（首页展示）
getAllSpecies(): Promise<SpeciesData>
```

### 3. 数据分类映射

后端 `bio_classification.clazz` → 前端 `category`：
- `鸟纲/Aves` → `birds`
- `哺乳纲/Mammalia` → `mammals`
- `两栖纲/Amphibia` → `amphibians`
- `昆虫纲/Insecta` → `insects`
- 植物 → `plants`
- 真菌 → `fungi`

## 🚀 如何使用

### 启动服务

#### 1. 启动后端（Spring Boot）
```bash
cd /Users/zengxiangjun/Desktop/bio/BiodiveristySystem/yudao-server
./start.sh
```

#### 2. 启动前端（React）
```bash
cd "/Users/zengxiangjun/Desktop/bio/Biodiversity Website"
npm run dev
```

前端将在 `http://localhost:3000` 启动（或 `http://localhost:5173`）

### 在React组件中使用

#### 示例1: 首页获取推荐物种
```typescript
import { getFeaturedSpecies } from '@/services/speciesService';

function HomePage() {
  const [species, setSpecies] = useState<Species[]>([]);
  
  useEffect(() => {
    getFeaturedSpecies(6).then(setSpecies);
  }, []);
  
  return (
    <div>
      {species.map(s => (
        <SpeciesCard key={s.id} species={s} />
      ))}
    </div>
  );
}
```

#### 示例2: 按分类分页查询
```typescript
import { getSpeciesByCategory } from '@/services/speciesService';

function MammalsPage() {
  const [data, setData] = useState({ list: [], total: 0 });
  const [page, setPage] = useState(1);
  
  useEffect(() => {
    getSpeciesByCategory('mammals', page, 20).then(setData);
  }, [page]);
  
  return (
    <div>
      <div>总数: {data.total}</div>
      {data.list.map(s => (
        <SpeciesCard key={s.id} species={s} />
      ))}
      <Pagination page={page} onChange={setPage} />
    </div>
  );
}
```

#### 示例3: 搜索物种
```typescript
import { searchSpecies } from '@/services/speciesService';

function SearchPage() {
  const [keyword, setKeyword] = useState('');
  const [results, setResults] = useState({ list: [], total: 0 });
  
  const handleSearch = () => {
    searchSpecies(keyword, 1, 20).then(setResults);
  };
  
  return (
    <div>
      <input value={keyword} onChange={e => setKeyword(e.target.value)} />
      <button onClick={handleSearch}>搜索</button>
      <div>找到 {results.total} 条结果</div>
      {results.list.map(s => (
        <SpeciesCard key={s.id} species={s} />
      ))}
    </div>
  );
}
```

## 📋 API响应格式

所有API返回标准格式：
```json
{
  "code": 0,           // 0表示成功
  "data": {
    "list": [...],     // 物种列表
    "total": 274       // 总数
  },
  "msg": ""            // 错误消息（如有）
}
```

物种对象结构（Species）：
```json
{
  "id": 1,
  "name": "狗獾",
  "scientificName": "Meles meles",
  "image": "http://test.yudao.iocoder.cn/...",
  "status": "Common",
  "category": "mammals",
  "morphology": "形态描述...",
  "habitat": "栖息地...",
  "distributionDescription": "分布描述...",
  "protectionLevel": null,
  "endangeredLevel": null
}
```

## 🐛 常见问题

### 1. CORS错误
确保后端已配置匿名访问：
- `application.yaml` 中 `security.permit-all-urls` 包含 `/admin-api/portal/**`
- Controller中没有 `@PreAuthorize` 注解

### 2. 代理不工作
检查 `vite.config.ts` 中代理配置，确保：
```typescript
'/admin-api/portal': {
  target: 'http://localhost:48084',
  changeOrigin: true,
}
```

### 3. TypeScript错误
TypeScript类型错误（如 `process`, `import.meta.env`）不影响运行，可以：
- 添加 `// @ts-ignore` 注释
- 或安装类型定义：`npm i -D @types/node`

### 4. 数据为空
检查：
1. 后端是否正常运行（端口48084）
2. 数据库中是否有数据（bio_animals, bio_plants等表）
3. 物种的 `displayed` 字段是否为1
4. 推荐物种API需要 `image` 字段不为空

## 📝 下一步工作

### 建议的功能实现顺序

1. **首页改造** ✅
   - 使用 `getFeaturedSpecies()` 获取每个分类的推荐物种
   - 展示分类标签导航

2. **物种列表页**
   - 使用 `getSpeciesByCategory()` 实现分页
   - 添加筛选条件（保护等级等）

3. **搜索功能**
   - 使用 `searchSpecies()` 实现关键词搜索
   - 高级搜索（分类、保护等级组合）

4. **物种详情页**
   - 使用 `getSpeciesDetail()` 获取完整信息
   - 展示形态、栖息地、分布等详细信息

5. **性能优化**
   - 添加React Query或SWR缓存
   - 图片懒加载
   - 虚拟滚动（大列表）

### 部署准备

#### 生产环境配置
修改 `config.ts` 中的生产环境API地址：
```typescript
export const API_BASE_URL = isDev 
  ? "/admin-api/portal"
  : "https://your-domain.com/admin-api/portal";  // 生产环境地址
```

#### CORS配置
确保后端生产环境允许前端域名：
```yaml
# application-prod.yaml
spring:
  web:
    cors:
      allowed-origins: "https://your-frontend-domain.com"
```

## ✅ 测试清单

- [x] 后端API可访问
- [x] 推荐物种API返回数据
- [x] 按分类查询API工作正常
- [x] 分页功能正确
- [x] 前端服务层已重写
- [x] Vite代理配置完成
- [ ] 前端组件集成API
- [ ] 首页展示推荐物种
- [ ] 物种列表页分页加载
- [ ] 搜索功能实现

---

**文档更新时间**: 2024-12-10
**状态**: ✅ 后端API就绪，前端服务层完成，等待组件集成
