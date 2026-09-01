# Icon 使用规范

## 基本原则

1. **禁止使用 Emoji 作为 UI 图标**
   - ❌ 错误：`🎨 🚀 ⚙️ 📊`
   - ✅ 正确：使用 SVG 图标库（Element Plus Icons / Lucide / 自定义 SVG）

2. **统一图标尺寸**
   - 标准尺寸：24px（默认）
   - 小尺寸：20px（紧凑场景）
   - 大尺寸：32px（强调场景）

3. **颜色继承**
   - 图标颜色应继承父元素文字颜色
   - 使用 `currentColor` 确保主题切换时自动适配

4. **交互状态**
   - Hover：使用 `--app-primary-light`
   - Active：使用 `--app-primary-dark`
   - Disabled：使用 `--app-text-disabled`

## 使用示例

### Element Plus Icon 组件
```vue
<template>
  <!-- 标准用法 -->
  <el-icon :size="24">
    <Search />
  </el-icon>
  
  <!-- 带颜色 -->
  <el-icon :size="24" color="var(--app-primary)">
    <Plus />
  </el-icon>
</template>
```

### Icon 组件（项目封装）
```vue
<template>
  <!-- 使用项目 Icon 组件 -->
  <Icon icon="ep:search" :size="24" />
  
  <!-- 自定义 SVG -->
  <Icon icon="svg-icon:custom-name" :size="24" />
</template>
```

## 常用图标映射

| 功能 | Element Plus Icon | 说明 |
|------|------------------|------|
| 搜索 | `ep:search` | 搜索框、查询按钮 |
| 新增 | `ep:plus` | 新增按钮 |
| 编辑 | `ep:edit` | 编辑操作 |
| 删除 | `ep:delete` | 删除操作 |
| 刷新 | `ep:refresh` | 重置、刷新 |
| 导出 | `ep:download` | 导出数据 |
| 导入 | `ep:upload` | 导入数据 |
| 设置 | `ep:setting` | 设置、配置 |
| 关闭 | `ep:close` | 关闭弹窗、标签 |
| 更多 | `ep:more` | 更多操作 |
| 返回 | `ep:arrow-left` | 返回上一页 |
| 前进 | `ep:arrow-right` | 下一步 |

## 生物多样性专用图标

| 功能 | 图标名称 | 说明 |
|------|---------|------|
| 动物 | `svg-icon:animal` | 动物管理 |
| 植物 | `svg-icon:plant` | 植物管理 |
| 真菌 | `svg-icon:fungi` | 真菌管理 |
| 生态系统 | `svg-icon:ecosystem` | 生态系统 |
| 监测 | `ep:view` | 监测记录 |
| 地图 | `ep:location` | WebGIS |

## CSS 样式规范

```scss
// Icon 容器
.icon-wrapper {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: var(--app-text);
  transition: color var(--app-transition-base);
  
  &:hover {
    color: var(--app-primary);
  }
  
  &.is-disabled {
    color: var(--app-text-disabled);
    cursor: not-allowed;
  }
}

// 可点击图标
.icon-button {
  cursor: pointer;
  padding: var(--app-space-2);
  border-radius: var(--app-radius-sm);
  transition: all var(--app-transition-base);
  
  &:hover {
    background-color: var(--app-surface-hover);
    color: var(--app-primary);
  }
  
  &:active {
    background-color: var(--app-surface-2);
  }
}
```

## 检查清单

- [ ] 所有 UI 图标使用 SVG，无 Emoji
- [ ] 图标尺寸统一（24/20/32）
- [ ] 图标颜色继承或使用 design tokens
- [ ] Hover/Active 状态定义清晰
- [ ] 深色模式下图标可见
