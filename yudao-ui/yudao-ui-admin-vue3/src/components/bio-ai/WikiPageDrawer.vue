<template>
  <el-drawer
    :model-value="visible"
    :title="page?.title || 'Wiki 页面'"
    direction="rtl"
    size="560px"
    @update:model-value="onClose"
  >
    <div v-if="loading" class="drawer-loading" v-loading="true">
      <div style="height: 200px"></div>
    </div>

    <div v-else-if="!page" class="drawer-empty">
      <el-empty description="未找到页面" />
    </div>

    <div v-else class="wiki-drawer-body">
      <div class="wiki-meta">
        <el-tag v-if="page.category" size="small">{{ page.category }}</el-tag>
        <el-tag v-if="page.status" size="small" :type="page.status === 'active' ? 'success' : 'warning'">
          {{ page.status }}
        </el-tag>
        <el-tag
          v-for="tag in (page.tags || [])"
          :key="tag"
          size="small"
          effect="plain"
        >
          {{ tag }}
        </el-tag>
      </div>

      <div v-if="page.slug" class="wiki-slug">/{{ page.slug }}</div>

      <div v-if="page.summary" class="wiki-summary">
        <div class="section-label">摘要</div>
        <div>{{ page.summary }}</div>
      </div>

      <div v-if="page.content" class="wiki-content">
        <div class="section-label">正文</div>
        <MarkdownRenderer :content="page.content" />
      </div>

      <div class="wiki-actions">
        <el-button size="small" @click="goToWikiPage">
          <el-icon><Link /></el-icon>
          在百科管理中打开
        </el-button>
      </div>
    </div>
  </el-drawer>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { Link } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import MarkdownRenderer from './MarkdownRenderer.vue'
import { getWikiPage, type WikiPageDetail } from '@/api/bio-ai/wiki'

const props = defineProps<{
  visible: boolean
  pageId?: number | null
}>()

const emit = defineEmits<{
  (e: 'update:visible', value: boolean): void
}>()

const router = useRouter()
const loading = ref(false)
const page = ref<WikiPageDetail | null>(null)

const loadPage = async (id: number) => {
  loading.value = true
  page.value = null
  try {
    const res: any = await getWikiPage(id)
    if (res?.code === 0) {
      page.value = res.data
    } else {
      ElMessage.error('加载 Wiki 页面失败: ' + (res?.msg || '未知错误'))
    }
  } catch (e: any) {
    ElMessage.error('加载 Wiki 页面失败: ' + (e?.message || e))
  } finally {
    loading.value = false
  }
}

watch(
  () => [props.visible, props.pageId],
  ([vis, id]) => {
    if (vis && id && typeof id === 'number') {
      loadPage(id)
    }
  },
  { immediate: true }
)

const onClose = (v: boolean) => {
  emit('update:visible', v)
}

const goToWikiPage = () => {
  if (!page.value?.id) return
  router.push({ path: '/bio-ai/wiki/index', query: { pageId: String(page.value.id) } })
  emit('update:visible', false)
}
</script>

<style lang="scss" scoped>
.drawer-loading,
.drawer-empty {
  padding: 24px;
}

.wiki-drawer-body {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.wiki-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.wiki-slug {
  font-family: monospace;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
}

.section-label {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  font-weight: 500;
  margin-bottom: 6px;
}

.wiki-summary {
  background: #fffbeb;
  border-left: 3px solid #f59e0b;
  padding: 10px 12px;
  border-radius: 4px;
  font-size: 14px;
  line-height: 1.6;
  color: #92400e;
}

.wiki-content {
  font-size: 14px;
  line-height: 1.7;
  color: var(--el-text-color-primary);
}

.wiki-actions {
  border-top: 1px solid var(--el-border-color-lighter);
  padding-top: 12px;
  display: flex;
  justify-content: flex-end;
}
</style>
