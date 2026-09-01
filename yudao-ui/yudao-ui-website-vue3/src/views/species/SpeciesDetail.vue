<template>
  <section>
    <el-breadcrumb separator="/" style="margin-bottom: 12px;">
      <el-breadcrumb-item to="/species">物种目录</el-breadcrumb-item>
      <el-breadcrumb-item>{{ headerTitle }}</el-breadcrumb-item>
    </el-breadcrumb>

    <el-card class="detail-card" shadow="always">
      <div class="header">
        <div class="title-block">
          <div class="eyebrow">Species Profile</div>
          <h1>{{ headerTitle }}</h1>
          <p v-if="latinName" class="latin">{{ latinName }}</p>
          <div v-if="taxonomyChips.length" class="taxonomy-chips">
            <span v-for="chip in taxonomyChips" :key="chip.label" class="chip">
              <span class="chip-label">{{ chip.label }}</span>
              <span class="chip-value">{{ chip.value }}</span>
            </span>
          </div>
          <div class="meta" v-if="habitat">
            <span class="bullet" aria-hidden="true">●</span>
            <span>生境：{{ habitat }}</span>
          </div>
        </div>
        <div class="quick-stats" v-if="detail.protectionLevel || detail.endangeredLevel">
          <div v-if="detail.protectionLevel" class="stat">
            <div class="label">保护等级</div>
            <div class="value">{{ detail.protectionLevel }}</div>
          </div>
          <div v-if="detail.endangeredLevel" class="stat">
            <div class="label">濒危等级</div>
            <div class="value">{{ detail.endangeredLevel }}</div>
          </div>
        </div>
      </div>

      <SpeciesGallery :images="images" />

      <div class="content">
        <section v-if="description" class="section">
          <header class="section-header">
            <h2>物种简介</h2>
            <div class="divider" />
          </header>
          <p class="body-text">{{ description }}</p>
        </section>

        <section class="section">
          <header class="section-header">
            <h2>基本信息</h2>
            <div class="divider" />
          </header>
          <div class="info-grid">
            <div class="info-item">
              <span class="label">门</span>
              <span class="value">{{ get(detail, 'phylum', '-') }}</span>
            </div>
            <div class="info-item">
              <span class="label">纲</span>
              <span class="value">{{ get(detail, 'class', '-') }}</span>
            </div>
            <div class="info-item">
              <span class="label">目</span>
              <span class="value">{{ get(detail, 'order', '-') }}</span>
            </div>
            <div class="info-item">
              <span class="label">科</span>
              <span class="value">{{ get(detail, 'family', '-') }}</span>
            </div>
            <div class="info-item">
              <span class="label">属</span>
              <span class="value">{{ get(detail, 'genus', '-') }}</span>
            </div>
          </div>
        </section>

        <section class="section" v-if="detail.distribution || detail.usage">
          <header class="section-header">
            <h2>生态与利用</h2>
            <div class="divider" />
          </header>
          <div class="extra-grid">
            <div v-if="detail.distribution" class="extra-card">
              <h3>分布范围</h3>
              <p>{{ detail.distribution }}</p>
            </div>
            <div v-if="detail.usage" class="extra-card">
              <h3>用途价值</h3>
              <p>{{ detail.usage }}</p>
            </div>
          </div>
        </section>

        <section class="section" v-if="videos.length">
          <header class="section-header">
            <h2>物种影像</h2>
            <div class="divider" />
          </header>
          <div class="media-grid">
            <div v-for="(video, index) in videos" :key="`${video}-${index}`" class="media-card">
              <video controls preload="metadata" :src="video" />
              <div class="media-footer">
                <span class="media-label">视频 {{ index + 1 }}</span>
                <el-link :href="video" type="primary" target="_blank">下载</el-link>
              </div>
            </div>
          </div>
        </section>
      </div>
    </el-card>
  </section>
</template>

<script setup lang="ts">
import { onMounted, ref, computed } from 'vue'
import { useRoute } from 'vue-router'
import { getSpeciesDetail } from '../../api/species'
import SpeciesGallery from '../../components/species/SpeciesGallery.vue'

function get(obj: any, key: string, def: any = undefined) {
  return obj && key in obj ? obj[key] : def
}

const route = useRoute()
const type = computed(() => (route.params.type as 'plant' | 'animal' | 'fungi') || 'plant')
const id = computed(() => route.params.id as string)

const detail = ref<Record<string, any>>({})

const images = computed<string[]>(() => {
  const candidate = detail.value?.images || detail.value?.gallery || detail.value?.photos
  if (Array.isArray(candidate) && candidate.length > 0) {
    return candidate
  }
  const urlFields = [
    'imageUrl',
    'thumbnail',
    'flowerImageUrl',
    'wholeImageUrl',
    'leafImageUrl',
    'communityImageUrl',
    'appearanceImageUrl'
  ]
  const urls = urlFields
    .map((field) => detail.value?.[field])
    .filter((value) => typeof value === 'string' && value.length > 0)
  return urls.length > 0 ? urls : []
})

const headerTitle = computed(() =>
  detail.value?.name || detail.value?.commonName || detail.value?.chineseName || detail.value?.title || '物种详情'
)
const latinName = computed(() =>
  detail.value?.latinName || detail.value?.scientificName || detail.value?.speciesNameLatin
)
const habitat = computed(() => detail.value?.habitat)
const description = computed(() =>
  detail.value?.description || detail.value?.intro || detail.value?.summary || detail.value?.morphology
)
const videos = computed<string[]>(() => {
  const src = detail.value?.videos
  if (Array.isArray(src)) {
    return src.filter((item: unknown) => typeof item === 'string' && item.trim().length > 0)
  }
  if (typeof src === 'string') {
    return src
      .split(',')
      .map((item: string) => item.trim())
      .filter((item: string) => item.length > 0)
  }
  if (typeof detail.value?.videoUrl === 'string' && detail.value.videoUrl.trim().length > 0) {
    return [detail.value.videoUrl.trim()]
  }
  return []
})

const taxonomyChips = computed(() => {
  const mapping = [
    { key: 'phylum', label: '门' },
    { key: 'class', label: '纲' },
    { key: 'order', label: '目' },
    { key: 'family', label: '科' },
    { key: 'genus', label: '属' }
  ]
  return mapping
    .map(({ key, label }) => ({ label, value: detail.value?.[key] }))
    .filter((item) => typeof item.value === 'string' && item.value.trim().length > 0)
})

async function fetch() {
  const res = await getSpeciesDetail(id.value, type.value)
  const data = res.data?.data || res.data
  detail.value = data || {}
}

onMounted(fetch)
</script>

<style scoped>
section {
  padding-bottom: var(--space-10);
}

.detail-card {
  border-radius: var(--radius-xl);
  padding: var(--space-6) var(--space-7);
  border: none;
  box-shadow: var(--shadow-lg);
  background: linear-gradient(180deg, rgba(246, 250, 255, 0.9) 0%, rgba(255, 255, 255, 0.95) 100%);
}

.header {
  display: flex;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: var(--space-6);
  align-items: flex-start;
}

.title-block {
  max-width: 620px;
}

.eyebrow {
  font-size: var(--text-xs);
  letter-spacing: 0.15em;
  text-transform: uppercase;
  color: var(--primary);
  margin-bottom: var(--space-2);
}

.title-block h1 {
  margin: 0;
  font-size: clamp(2.2rem, 3vw, 2.8rem);
  color: var(--text-strong);
  line-height: 1.15;
}

.latin {
  margin: var(--space-3) 0 0;
  font-size: var(--text-lg);
  color: var(--text-muted);
  font-style: italic;
}

.meta {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  margin-top: var(--space-4);
  color: var(--text);
  font-weight: 500;
  padding: var(--space-2) var(--space-3);
  background: rgba(64, 158, 255, 0.12);
  border-radius: var(--radius-full);
}

.meta .bullet {
  font-size: var(--text-base);
  color: var(--primary);
}

.taxonomy-chips {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-top: var(--space-4);
}

.taxonomy-chips .chip {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-2) var(--space-3);
  border-radius: var(--radius-full);
  background: var(--bg);
  box-shadow: inset 0 0 0 1px rgba(64, 158, 255, 0.25);
  font-size: var(--text-sm);
}

.taxonomy-chips .chip-label {
  color: var(--text-muted);
}

.taxonomy-chips .chip-value {
  font-weight: 600;
  color: var(--text);
}

.quick-stats {
  display: flex;
  gap: var(--space-4);
}

.stat {
  min-width: 140px;
  padding: var(--space-3) var(--space-4);
  background: var(--bg);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);
}

.stat .label {
  font-size: var(--text-xs);
  text-transform: uppercase;
  color: var(--text-muted);
  letter-spacing: 0.08em;
}

.stat .value {
  font-size: var(--text-lg);
  font-weight: 700;
  margin-top: var(--space-2);
}

.content {
  display: flex;
  flex-direction: column;
  gap: var(--space-8);
}

.section {
  display: grid;
  gap: var(--space-4);
}

.section-header {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.section-header h2 {
  margin: 0;
  font-size: var(--text-xl);
  font-weight: 700;
}

.divider {
  width: 60px;
  height: 3px;
  border-radius: var(--radius-full);
  background: var(--primary);
}

.body-text {
  margin: 0;
  line-height: 1.8;
  color: var(--text);
  font-size: var(--text-base);
  text-align: justify;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: var(--space-3);
}

.info-item {
  padding: var(--space-3) var(--space-4);
  background: var(--bg);
  border-radius: var(--radius-lg);
  box-shadow: inset 0 0 0 1px rgba(0, 0, 0, 0.05);
  display: grid;
  gap: var(--space-1);
}

.info-item .label {
  font-size: var(--text-sm);
  color: var(--text-muted);
}

.info-item .value {
  font-weight: 600;
  font-size: var(--text-lg);
}

.extra-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: var(--space-4);
}

.extra-card {
  background: var(--bg);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
  box-shadow: var(--shadow-sm);
  display: grid;
  gap: var(--space-2);
}

.extra-card h3 {
  margin: 0;
  font-size: var(--text-lg);
}

.extra-card p {
  margin: 0;
  color: var(--text);
  line-height: 1.7;
}

.media-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: var(--space-4);
}

.media-card {
  background: var(--bg);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
  box-shadow: var(--shadow-sm);
  display: grid;
  gap: var(--space-3);
}

.media-card video {
  width: 100%;
  border-radius: var(--radius-md);
  background: #000;
}

.media-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  font-size: var(--text-sm);
  color: var(--text-muted);
}

.media-label {
  font-weight: 600;
}

@media (max-width: 768px) {
  .detail-card {
    padding: var(--space-5);
  }

  .quick-stats {
    width: 100%;
    justify-content: space-between;
  }
}

@media (max-width: 520px) {
  .detail-card {
    padding: var(--space-4);
  }

  .quick-stats {
    flex-direction: column;
  }

  .stat {
    width: 100%;
  }
}
</style>
