<template>
  <div class="report-navigator">
    <div class="navigator-header">
      <el-icon><Menu /></el-icon>
      <span class="title">目录</span>
    </div>

    <el-scrollbar class="navigator-content">
      <el-tree
        ref="treeRef"
        :data="sections"
        :props="{ label: 'title', children: 'children' }"
        :expand-on-click-node="false"
        :highlight-current="true"
        default-expand-all
        @node-click="handleNodeClick"
      >
        <template #default="{ node, data }">
          <div class="tree-node">
            <el-icon v-if="data.icon" class="node-icon"><component :is="data.icon" /></el-icon>
            <span class="node-title">{{ node.label }}</span>
            <el-tag v-if="data.level" size="small" :type="getLevelType(data.level)">
              {{ data.level }}
            </el-tag>
          </div>
        </template>
      </el-tree>
    </el-scrollbar>

    <!-- 快速定位 -->
    <div class="quick-nav">
      <el-input
        v-model="searchQuery"
        placeholder="搜索章节..."
        size="small"
        clearable
        prefix-icon="Search"
        @input="filterSections"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch, type Component } from 'vue'
import { Menu, Document, PieChart, Warning, Setting } from '@element-plus/icons-vue'
import type { ElTree } from 'element-plus'

defineOptions({ name: 'ReportNavigator' })

interface SectionNode {
  id: string
  title: string
  level?: string
  icon?: Component
  children?: SectionNode[]
}

const props = defineProps<{
  sections: SectionNode[]
}>()

const emit = defineEmits<{
  (e: 'navigate', sectionId: string): void
}>()

const treeRef = ref<InstanceType<typeof ElTree>>()
const searchQuery = ref('')

// 默认章节结构
const defaultSections: SectionNode[] = [
  { id: 'executive-summary', title: '执行摘要', level: '摘要', icon: Document },
  { id: 'data-overview', title: '数据概述', level: '数据', icon: Document },
  { id: 'analysis', title: '分析', level: '分析', icon: PieChart,
    children: [
      { id: 'species-distribution', title: '物种分布', level: '分析' },
      { id: 'diversity-index', title: '多样性指数', level: '分析' },
      { id: 'trend-analysis', title: '趋势分析', level: '分析' }
    ]
  },
  { id: 'conclusion', title: '结论与建议', level: '结论', icon: Warning },
  { id: 'appendix', title: '附录', level: '附录', icon: Setting }
]

const sections = computed(() => props.sections.length > 0 ? props.sections : defaultSections)

const getLevelType = (level: string) => {
  const map: Record<string, string> = {
    '摘要': 'info',
    '数据': 'primary',
    '分析': 'warning',
    '结论': 'success',
    '附录': 'info'
  }
  return map[level] || 'info'
}

const handleNodeClick = (data: SectionNode) => {
  emit('navigate', data.id)
  // 平滑滚动到对应位置
  const element = document.getElementById(data.id)
  if (element) {
    element.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }
}

// 简单的章节过滤
const filterSections = () => {
  if (!treeRef.value) return
  // Element Plus Tree 的 filter 方法需要配合 filter-node-method 使用
  // 这里简化处理，直接展开所有节点
  treeRef.value.setCurrentKey(undefined)
}

// 监听章节变化
watch(() => props.sections, () => {
  // 章节变化时重新初始化
}, { deep: true })

onMounted(() => {
  // 初始化树
})

defineExpose({
  setCurrentSection: (sectionId: string) => {
    treeRef.value?.setCurrentKey(sectionId)
  },
  expandAll: () => {
    // 展开所有节点
  }
})
</script>

<style lang="scss" scoped>
.report-navigator {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: var(--el-bg-color);
  border-right: 1px solid var(--el-border-color-lighter);

  .navigator-header {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 12px 16px;
    border-bottom: 1px solid var(--el-border-color-lighter);

    .el-icon {
      color: var(--el-color-primary);
      font-size: 18px;
    }

    .title {
      font-weight: 600;
      font-size: 14px;
      color: var(--el-text-color-primary);
    }
  }

  .navigator-content {
    flex: 1;
    overflow-y: auto;
    padding: 8px 0;

    :deep(.el-tree) {
      background: transparent;

      .el-tree-node {
        .el-tree-node__content {
          height: auto;
          padding: 8px 12px;
          border-radius: 6px;
          margin: 2px 8px;

          &:hover {
            background: var(--el-fill-color-lighter);
          }

          &.is-current {
            background: var(--el-color-primary-light-9);

            .node-title {
              color: var(--el-color-primary);
              font-weight: 600;
            }
          }
        }
      }
    }

    .tree-node {
      display: flex;
      align-items: center;
      gap: 8px;
      flex: 1;

      .node-icon {
        color: var(--el-text-color-secondary);
        flex-shrink: 0;
      }

      .node-title {
        flex: 1;
        font-size: 13px;
        color: var(--el-text-color-regular);
      }

      .el-tag {
        flex-shrink: 0;
      }
    }
  }

  .quick-nav {
    padding: 12px;
    border-top: 1px solid var(--el-border-color-lighter);
  }
}
</style>
