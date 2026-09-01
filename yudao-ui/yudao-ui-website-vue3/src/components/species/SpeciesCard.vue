<template>
  <el-card class="species-card" shadow="hover" @click="goDetail">
    <div class="thumb" v-if="imgSrc">
      <img :src="imgSrc" :alt="title" />
    </div>
    <div class="content">
      <h4 class="title">{{ title }}</h4>
      <p class="subtitle" v-if="subTitle">{{ subTitle }}</p>
      <div class="chips">
        <span class="chip" :class="typeChipClass">
          <span class="dot" />
          {{ typeLabel }}
        </span>
        <span v-if="protectionLabel" class="chip chip-protection">{{ protectionLabel }}</span>
        <span v-if="statusLabel" class="chip" :class="statusChipClass">{{ statusLabel }}</span>
        <span v-if="familyName" class="chip chip-tax">科：{{ familyName }}</span>
        <span v-if="genusName" class="chip chip-tax">属：{{ genusName }}</span>
      </div>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'

const props = defineProps<{
  item: Record<string, any>
  type: 'plant' | 'animal' | 'fungi'
}>()

const router = useRouter()
const id = computed(() => props.item?.id ?? props.item?.speciesId ?? props.item?.uuid ?? '')
const imgSrc = computed(() => props.item?.thumbnail || props.item?.cover || props.item?.imageUrl || '')
const title = computed(() => props.item?.name || props.item?.commonName || props.item?.title || '未知物种')
const subTitle = computed(() => props.item?.latinName || props.item?.scientificName || '')
const detailPath = computed(() => `/species/detail/${props.type}/${id.value}`)

const goDetail = () => {
  if (!id.value) return
  router.push(detailPath.value)
}

// chips: type
const typeLabel = computed(() => props.type === 'plant' ? '植物' : props.type === 'animal' ? '动物' : '真菌')
const typeChipClass = computed(() => `chip-type-${props.type}`)

// chips: conservation status (robust mapping)
const rawStatus = computed(() => {
  return props.item?.endangeredLevel || props.item?.iucn || props.item?.iucnStatus || props.item?.status || props.item?.conservationStatus || ''
})
function normalizeStatus(s: string): string {
  const v = String(s || '').toUpperCase()
  if (/CR|极危/.test(v)) return 'CR'
  if (/EN|濒危/.test(v)) return 'EN'
  if (/VU|易危/.test(v)) return 'VU'
  if (/NT|近危/.test(v)) return 'NT'
  if (/LC|无危|低危/.test(v)) return 'LC'
  return ''
}
const statusCode = computed(() => normalizeStatus(rawStatus.value))
const statusLabel = computed(() => {
  switch (statusCode.value) {
    case 'CR': return '极危 (CR)'
    case 'EN': return '濒危 (EN)'
    case 'VU': return '易危 (VU)'
    case 'NT': return '近危 (NT)'
    case 'LC': return '无危 (LC)'
    default: return ''
  }
})
const statusChipClass = computed(() => statusCode.value ? `chip-status-${statusCode.value.toLowerCase()}` : '')
const protectionLabel = computed(() => props.item?.protectionLevel || props.item?.protection || props.item?.protectionStatus || '')

// chips: taxonomy
const familyName = computed(() => props.item?.family || props.item?.familyName || '')
const genusName = computed(() => props.item?.genus || props.item?.genusName || '')
</script>

<style scoped>
.species-card {
  display: block;
  border-radius: var(--radius-lg);
  overflow: hidden;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
  height: 100%;
  background: var(--bg);
  border: 1px solid var(--border);
  cursor: pointer;
}

.species-card:hover {
  transform: translateY(-3px);
  box-shadow: var(--shadow-lg);
  border-color: var(--primary-light);
}

.thumb {
  width: 100%;
  height: 180px;
  overflow: hidden;
  background: var(--bg-muted);
  position: relative;
}

.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.3s ease;
}

.species-card:hover .thumb img {
  transform: scale(1.05);
}

.content {
  padding: var(--space-4);
}

.title {
  margin: 0 0 var(--space-2);
  font-size: var(--text-lg);
  font-weight: 700;
  color: var(--text);
  line-height: 1.4;
}

.subtitle {
  margin: 0 0 var(--space-2);
  color: var(--text-muted);
  font-size: var(--text-sm);
  font-style: italic;
}

@media (max-width: 640px) {
  .thumb {
    height: 160px;
  }
  
  .content {
    padding: var(--space-3);
  }
}
</style>
