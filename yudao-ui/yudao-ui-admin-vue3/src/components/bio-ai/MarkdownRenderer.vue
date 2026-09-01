<template>
  <div class="markdown-renderer" v-html="renderedContent"></div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { marked } from 'marked'
import DOMPurify from 'dompurify'

defineOptions({ name: 'MarkdownRenderer' })

interface Props {
  content: string
  sanitize?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  sanitize: true
})

// 配置marked
marked.setOptions({
  gfm: true,
  breaks: true
})

const renderedContent = computed(() => {
  if (!props.content) return ''
  
  try {
    const html = marked.parse(props.content) as string
    return props.sanitize ? DOMPurify.sanitize(html) : html
  } catch (error) {
    console.error('Markdown渲染错误:', error)
    return props.content
  }
})
</script>

<style lang="scss" scoped>
.markdown-renderer {
  color: var(--el-text-color-primary);
  font-size: 14px;
  line-height: 1.6;
  word-break: break-word;

  :deep(p) {
    margin: 0 0 12px 0;

    &:last-child {
      margin-bottom: 0;
    }
  }

  :deep(h1), :deep(h2), :deep(h3), :deep(h4), :deep(h5), :deep(h6) {
    margin: 16px 0 8px 0;
    font-weight: 600;
    line-height: 1.4;

    &:first-child {
      margin-top: 0;
    }
  }

  :deep(h1) { font-size: 1.5em; }
  :deep(h2) { font-size: 1.3em; }
  :deep(h3) { font-size: 1.1em; }

  :deep(ul), :deep(ol) {
    margin: 8px 0;
    padding-left: 24px;

    li {
      margin: 4px 0;
    }
  }

  :deep(blockquote) {
    margin: 12px 0;
    padding: 8px 16px;
    border-left: 4px solid var(--el-color-primary);
    background-color: var(--el-fill-color-lighter);
    color: var(--el-text-color-regular);

    p {
      margin: 0;
    }
  }

  :deep(pre) {
    margin: 12px 0;
    padding: 12px 16px;
    background-color: var(--el-fill-color);
    border: 1px solid var(--el-border-color);
    border-radius: 6px;
    overflow-x: auto;

    code {
      color: var(--el-text-color-primary);
      background: none;
      padding: 0;
      font-size: 13px;
    }
  }

  :deep(code) {
    font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
    font-size: 0.9em;
    padding: 2px 6px;
    background-color: var(--el-fill-color-lighter);
    border-radius: 3px;
    color: var(--el-color-danger);
  }

  :deep(table) {
    width: 100%;
    margin: 12px 0;
    border-collapse: collapse;

    display: block;
    overflow-x: auto;

    th, td {
      padding: 8px 12px;
      border: 1px solid var(--el-border-color);
      text-align: left;
    }

    th {
      background-color: var(--el-fill-color-lighter);
      font-weight: 500;
    }

    tr:nth-child(even) {
      background-color: var(--el-fill-color-extra-light);
    }
  }

  :deep(a) {
    color: var(--el-color-primary);
    text-decoration: none;

    &:hover {
      text-decoration: underline;
    }
  }

  :deep(img) {
    max-width: 100%;
    border-radius: 4px;
  }

  :deep(hr) {
    margin: 16px 0;
    border: none;
    border-top: 1px solid var(--el-border-color);
  }

  :deep(strong) {
    font-weight: 600;
  }

  :deep(em) {
    font-style: italic;
  }
}
</style>
