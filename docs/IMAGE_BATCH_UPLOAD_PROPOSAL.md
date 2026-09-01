# 物种图片批量上传与自动匹配方案

> **版本**：2.0  
> **更新日期**：2025-12-18  
> **状态**：已实现（植物模块），待扩展（动物、真菌模块）

## 1. 背景与需求

在生物多样性管理系统中，物种名录（植物、动物、真菌）需要关联多张图片（如植物的根、茎、叶、花、果等不同部位）。

**当前痛点**：图片需要逐张手动上传并关联到物种，对于大量物种数据录入效率极低。

**目标**：实现图片批量上传，系统自动根据文件夹名称匹配到对应物种。

### 1.1 当前实现状态

| 模块 | 状态 | API路径 |
|------|------|---------|
| 植物 | ✅ 已完成 | `/bio/species/plants/batch-upload-images` |
| 动物 | ⏳ 待开发 | `/bio/species/animals/batch-upload-images` |
| 真菌 | ⏳ 待开发 | `/bio/species/fungi/batch-upload-images` |

---

## 2. 方案概述

### 2.1 核心流程

```
┌──────────────────┐     ┌──────────────────┐     ┌──────────────────┐
│  用户上传ZIP文件  │────>│  后端解压处理     │────>│  自动匹配更新DB   │
│  (按规范组织)     │     │  上传到文件存储   │     │  返回匹配结果     │
└──────────────────┘     └──────────────────┘     └──────────────────┘
```

### 2.2 工作原理

1. **用户准备**：按规范组织图片文件夹，打包成ZIP
2. **上传ZIP**：在管理后台上传ZIP文件
3. **后端处理**：
   - 解压ZIP到临时目录
   - 遍历目录结构，识别物种名和部位
   - 调用文件上传API，将图片存入数据库
   - 根据物种名匹配数据库记录
   - 更新对应图片字段
4. **返回结果**：统计匹配成功/失败数量

---

## 3. ZIP文件规范

### 3.1 目录结构

支持两种结构（系统会自动检测）：

**方式1：直接物种目录**
```
plant-images.zip
  ├── 物种中文名1/
  │   ├── 群落/
  │   │   └── image.jpg
  │   ├── 全株/
  │   │   └── image.jpg
  │   └── ...
  └── 物种中文名2/
      └── ...
```

**方式2：带根文件夹（推荐，方便整理）**
```
plant-images.zip
  └── 根文件夹（任意名称）/
      ├── 物种中文名1/
      │   ├── 群落/
      │   │   └── image.jpg
      │   ├── 全株/
      │   │   └── image.jpg
      │   └── ...
      └── 物种中文名2/
          └── ...
```

### 3.2 命名规范

| 层级 | 规范 | 示例 |
|------|------|------|
| 第一层 | 物种中文名（必须与数据库一致） | `红松`、`蒙古栎` |
| 第二层 | 部位名称 | `群落`、`全株`、`茎`、`根`、`叶`、`花`、`果` |
| 第三层 | 图片文件 | 支持 jpg、jpeg、png、webp |

### 3.3 部位名称映射

**植物模块**
| 文件夹名 | 数据库字段 |
|----------|------------|
| 群落 | community_image_url |
| 全株 | whole_image_url |
| 茎 | stem_image_url |
| 根 | root_image_url |
| 叶 | leaf_image_url |
| 花 | flower_image_url |
| 果 | fruit_image_url |

**动物模块（待开发）**
| 文件夹名 | 数据库字段 |
|----------|------------|
| 整体 | whole_image_url |
| 头部 | head_image_url |
| 侧面 | side_image_url |
| 尾部 | tail_image_url |
| 足迹 | footprint_image_url |

**真菌模块（待开发）**
| 文件夹名 | 数据库字段 |
|----------|------------|
| 整体 | whole_image_url |
| 菌盖 | cap_image_url |
| 菌柄 | stipe_image_url |
| 孢子 | spore_image_url |

---

## 4. 技术实现

### 4.1 后端API设计

```
POST /admin-api/bio/species/plants/batch-upload-images
Content-Type: multipart/form-data
Body: file (ZIP文件，最大500MB)

Response:
{
  "code": 0,
  "data": {
    "totalSpecies": 10,        // ZIP中包含的物种数
    "matchedSpecies": 8,       // 成功匹配的物种数
    "unmatchedSpecies": 2,     // 未匹配的物种数
    "totalImages": 45,         // 总图片数
    "uploadedImages": 40,      // 成功上传的图片数
    "unmatchedList": ["山杨", "香杨"],  // 未匹配的物种名列表
    "errorMessage": null       // 错误信息（如有）
  }
}
```

### 4.2 后端核心逻辑

**关键代码位置**：`BioPlantsServiceImpl.java`

```java
@Override
public BatchImageUploadResultVO batchUploadImages(MultipartFile zipFile) {
    BatchImageUploadResultVO result = new BatchImageUploadResultVO();
    Path tempDir = null;
    
    try {
        // 1. 创建临时目录
        tempDir = Files.createTempDirectory("plant-images-");
        
        // 2. 解压ZIP文件
        unzipFile(zipFile.getInputStream(), tempDir);
        
        // 3. 检测根文件夹（自动适应两种ZIP结构）
        Path baseDir = detectBaseDir(tempDir);
        
        // 4. 遍历物种目录
        for (Path speciesDir : Files.list(baseDir)) {
            if (!Files.isDirectory(speciesDir)) continue;
            String speciesName = speciesDir.getFileName().toString();
            if (speciesName.startsWith(".") || speciesName.equals("__MACOSX")) continue;
            
            result.setTotalSpecies(result.getTotalSpecies() + 1);
            
            // 5. 查询数据库匹配物种
            BioPlantsDO plant = findByChineseName(speciesName);
            if (plant == null) {
                result.getUnmatchedList().add(speciesName);
                result.setUnmatchedSpecies(result.getUnmatchedSpecies() + 1);
                continue;
            }
            result.setMatchedSpecies(result.getMatchedSpecies() + 1);
            
            // 6. 遍历部位目录，上传图片
            Map<String, List<String>> partUrls = processPartDirectories(speciesDir);
            
            // 7. 更新数据库（覆盖模式）
            if (!partUrls.isEmpty()) {
                updatePlantImages(plant.getPlantId(), partUrls);
            }
        }
    } finally {
        // 8. 清理临时目录
        if (tempDir != null) deleteDirectory(tempDir);
    }
    return result;
}
```

### 4.3 部位名称映射常量

```java
private static final Map<String, String> PART_MAPPING = new HashMap<>();
static {
    PART_MAPPING.put("群落", "community_image_url");
    PART_MAPPING.put("全株", "whole_image_url");
    PART_MAPPING.put("茎", "stem_image_url");
    PART_MAPPING.put("根", "root_image_url");
    PART_MAPPING.put("叶", "leaf_image_url");
    PART_MAPPING.put("花", "flower_image_url");
    PART_MAPPING.put("果", "fruit_image_url");
}
```

### 4.4 根文件夹自动检测

```java
private Path detectBaseDir(Path tempDir) {
    Path[] dirs = Files.list(tempDir)
        .filter(Files::isDirectory)
        .filter(p -> !p.getFileName().toString().startsWith("."))
        .filter(p -> !p.getFileName().toString().equals("__MACOSX"))
        .toArray(Path[]::new);
    
    // 如果只有一个顶层目录，且该目录下有子目录，则认为是根文件夹
    if (dirs.length == 1) {
        long subDirCount = Files.list(dirs[0])
            .filter(Files::isDirectory)
            .filter(p -> !p.getFileName().toString().startsWith("."))
            .count();
        if (subDirCount > 0) {
            return dirs[0];  // 进入根文件夹
        }
    }
    return tempDir;  // 直接使用临时目录
}
```

### 4.3 前端界面

在植物名录页面添加"批量上传图片"按钮：

```vue
<el-button @click="handleBatchUpload">
  <Icon icon="ep:upload-filled" />
  批量上传图片
</el-button>

<el-dialog v-model="batchUploadVisible" title="批量上传图片">
  <el-upload
    :action="batchUploadUrl"
    :headers="uploadHeaders"
    :on-success="handleUploadSuccess"
    accept=".zip"
    :limit="1"
  >
    <el-button type="primary">选择ZIP文件</el-button>
  </el-upload>
  
  <template #footer>
    <div>上传结果将显示匹配统计</div>
  </template>
</el-dialog>
```

---

## 5. 多图片支持

系统支持每个部位多张图片，存储格式为逗号分隔的URL：

```sql
-- 数据库存储示例
stem_image_url = "http://domain/file/001.jpg,http://domain/file/002.jpg"
```

前端自动解析并显示为图片列表。

---

## 6. 配置说明

### 6.1 文件大小限制

**后端配置** (`application.yaml`)：
```yaml
spring:
  servlet:
    multipart:
      max-file-size: 500MB
      max-request-size: 500MB
```

**前端限制** (`BatchUploadImages.vue`)：
```javascript
const maxSize = 500 * 1024 * 1024  // 500MB
```

### 6.2 权限配置

菜单权限ID：`5017`（Bio模块预留ID范围5000-5049）
权限标识：`bio:plants:batch-upload`

---

## 7. 注意事项

1. **物种名必须完全匹配**：文件夹名需与数据库中的`chinese_name`字段完全一致
2. **先导入名录再上传图片**：图片只能匹配已存在的物种记录
3. **ZIP大小限制**：最大500MB
4. **图片格式**：支持 jpg、jpeg、png、gif、bmp、webp
5. **覆盖规则**：重复上传会**覆盖**已有图片URL（同一部位）
6. **macOS用户**：ZIP中的 `__MACOSX` 和 `._` 隐藏文件会自动过滤

---

## 8. 未来优化计划

### 8.1 分片上传（适用于GB级文件）

当前方案在500MB以上可能出现问题：
- 内存溢出风险
- 请求超时
- 网络中断需重传

**分片上传方案**：
```
┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│ 前端切片     │────>│ 逐片上传     │────>│ 后端合并     │
│ (5MB/片)    │     │ 带断点续传   │     │ 处理图片     │
└─────────────┘     └─────────────┘     └─────────────┘
```

**技术要点**：
- 使用 `spark-md5` 计算文件hash
- 前端使用 `Blob.slice()` 切片
- 后端维护分片状态，支持断点续传
- 合并后触发批量上传逻辑

### 8.2 追加模式

当前为覆盖模式，未来可增加选项：
- **覆盖**：新图片替换旧图片
- **追加**：新图片添加到现有图片后面

### 8.3 图片去重

基于图片内容hash判断是否已存在，避免重复上传相同图片。

---

## 9. 扩展到动物、真菌模块

### 9.1 开发步骤

1. **Service层**：复制 `BioPlantsServiceImpl.batchUploadImages()` 方法
2. **修改映射**：更新 `PART_MAPPING` 为对应模块的部位
3. **Controller**：添加 `/batch-upload-images` 端点
4. **前端**：复制 `BatchUploadImages.vue` 组件
5. **菜单权限**：添加对应权限（动物5167，真菌5187）

### 9.2 代码复用建议

可抽取通用基类：
```java
public abstract class BaseBatchImageUploadService<T> {
    protected abstract Map<String, String> getPartMapping();
    protected abstract T findByChineseName(String name);
    protected abstract void updateImages(Integer id, Map<String, List<String>> urls);
    
    public BatchImageUploadResultVO batchUploadImages(MultipartFile zipFile) {
        // 通用逻辑...
    }
}
```

---

## 10. 版本记录

| 版本 | 日期 | 说明 |
|------|------|------|
| 1.0 | 2025-12-18 | 初始方案 |
| 2.0 | 2025-12-18 | 实现植物模块，添加进度条、根文件夹检测、详细技术文档 |
