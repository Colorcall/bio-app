<template>
  <div class="gallery" v-if="displayImages.length">
    <el-image
      v-for="(src, idx) in displayImages"
      :key="idx"
      :src="src"
      :preview-src-list="displayImages"
      fit="cover"
      loading="lazy"
      class="gallery-item"
    >
      <template #error>
        <div class="fallback">加载失败</div>
      </template>
    </el-image>
  </div>
  <el-empty v-else description="暂无图片" />
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ images: string[] | undefined }>()

const displayImages = computed(() =>
  (props.images || [])
    .map((src) => (typeof src === 'string' ? src.trim() : ''))
    .filter((src) => src.length > 0)
)
</script>

<style scoped>
.gallery {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: var(--space-4);
  margin: var(--space-5) 0;
}

.gallery-item {
  width: 100%;
  aspect-ratio: 4 / 3;
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);
  background: var(--bg-muted);
  overflow: hidden;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.gallery-item:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-md);
}

.fallback {
  display: grid;
  place-content: center;
  height: 100%;
  color: var(--text-muted);
  font-size: var(--text-sm);
}

@media (max-width: 640px) {
  .gallery {
    grid-template-columns: 1fr;
    gap: var(--space-3);
  }

  .gallery-item {
    aspect-ratio: 3 / 2;
  }
}
</style>
