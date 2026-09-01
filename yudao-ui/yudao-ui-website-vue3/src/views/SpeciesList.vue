<template>
  <section>
    <h2>{{ isProtectedMode ? '珍稀保护物种' : '物种目录' }}</h2>
    <div class="filters card border-0 shadow-sm mb-4">
      <div class="card-body">
        <div class="row g-3 align-items-center">
          <div class="col-12 col-md-4 col-lg-3">
            <el-input v-model="keyword" class="w-100" placeholder="搜索物种名称" clearable @keyup.enter="fetch()" />
          </div>
          <div v-if="active==='animal'" class="col-12 col-md-3 col-lg-2">
            <el-select
              v-model="classId"
              class="w-100"
              filterable
              clearable
              placeholder="纲 (选择)"
              :disabled="isProtectedMode"
              @visible-change="(v:boolean)=>{ if(v) loadClassOptions() }"
              @change="onClassChange"
            >
              <el-option v-for="opt in classOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
            </el-select>
          </div>
          <div class="col-12 col-md-3 col-lg-2">
            <el-select
              v-model="familyId"
              class="w-100"
              filterable
              clearable
              placeholder="科 (选择)"
              :disabled="isProtectedMode"
              @visible-change="(v:boolean)=>{ if(v) loadFamilyOptions() }"
              @change="onFamilyChange"
            >
              <el-option v-for="opt in familyOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
            </el-select>
          </div>
          <div class="col-12 col-md-3 col-lg-2">
            <el-select
              v-model="genusId"
              class="w-100"
              filterable
              clearable
              placeholder="属 (选择)"
              :disabled="isProtectedMode"
              @visible-change="(v:boolean)=>{ if(v) loadGenusOptions() }"
            >
              <el-option v-for="opt in genusOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
            </el-select>
          </div>
          <div class="col-12 col-md-2 col-lg-2 d-flex gap-2">
            <el-button type="primary" class="flex-grow-1" @click="onSearch">查询</el-button>
          </div>
          <div class="col-12 col-lg-3 d-flex justify-content-lg-end">
            <el-radio-group v-model="viewMode" size="small">
              <el-radio-button label="cards">卡片</el-radio-button>
              <el-radio-button label="table">表格</el-radio-button>
            </el-radio-group>
          </div>
        </div>
      </div>
    </div>
    <el-tabs v-model="active" @tab-change="onTabChange" class="tabs">
      <el-tab-pane :label="tabLabel('plant')" name="plant" />
      <el-tab-pane :label="tabLabel('animal')" name="animal" />
      <el-tab-pane :label="tabLabel('fungi')" name="fungi" />
    </el-tabs>
    <div v-if="viewMode === 'cards'" class="row g-4">
      <div v-for="item in list" :key="item.id || item.uuid" class="col-12 col-sm-6 col-lg-4 col-xxl-3 d-flex">
        <SpeciesCard class="flex-grow-1" :item="item" :type="active" />
      </div>
    </div>
    <div v-else>
      <SpeciesTable :list="list" :type="active" />
    </div>
    <div class="pager">
      <el-pagination
        background
        layout="total, prev, pager, next"
        :current-page="pageNo"
        :page-size="pageSize"
        :total="total"
        @current-change="onPageChange"
      />
    </div>
  </section>
</template>
<script setup lang="ts">
import { ref, onMounted, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getPlants, getAnimals, getFungi, searchSpecies, getProtectedSpeciesPage, listFamilies, listGenus, listClasses } from '../api/species'
import SpeciesCard from '../components/species/SpeciesCard.vue'
import SpeciesTable from '../components/species/SpeciesTable.vue'

const route = useRoute()
const router = useRouter()
const active = ref<'plant' | 'animal' | 'fungi'>('plant')
const validTypes: Array<'plant' | 'animal' | 'fungi'> = ['plant', 'animal', 'fungi']
const keyword = ref('')
const family = ref('')
const genus = ref('')
const familyId = ref<number | undefined>(undefined)
const genusId = ref<number | undefined>(undefined)
const classId = ref<number | undefined>(undefined)
const familyOptions = ref<Array<{ id: number; name: string }>>([])
const genusOptions = ref<Array<{ id: number; name: string; familyId?: number }>>([])
const classOptions = ref<Array<{ id: number; name: string }>>([])
const viewMode = ref<'cards' | 'table'>('cards')
const pageNo = ref(1)
const pageSize = ref(12)
const total = ref(0)
const list = ref<any[]>([])
const isProtectedMode = computed(() => {
  const value = route.query.protected
  if (Array.isArray(value)) return value.includes('1') || value.includes('true')
  return value === '1' || value === 'true'
})
const tabBaseLabels: Record<'plant' | 'animal' | 'fungi', string> = {
  plant: '植物',
  animal: '动物',
  fungi: '真菌'
}
const tabLabel = (type: 'plant' | 'animal' | 'fungi') =>
  isProtectedMode.value ? `${tabBaseLabels[type]}（保护）` : tabBaseLabels[type]

function resolveTypeQuery(value: unknown): 'plant' | 'animal' | 'fungi' {
  const normalize = (input: unknown): 'plant' | 'animal' | 'fungi' | null => {
    if (typeof input !== 'string') return null
    const lower = input.toLowerCase()
    return validTypes.includes(lower as any) ? (lower as 'plant' | 'animal' | 'fungi') : null
  }
  if (Array.isArray(value)) {
    for (const item of value) {
      const normalized = normalize(item)
      if (normalized) return normalized
    }
    return 'plant'
  }
  return normalize(value) ?? 'plant'
}

function syncActiveFromRoute(): boolean {
  const resolved = resolveTypeQuery(route.query.type)
  if (active.value !== resolved) {
    active.value = resolved
    return true
  }
  return false
}

function normalizeItem(raw: any, type: 'plant' | 'animal' | 'fungi') {
  const id =
    raw?.id ??
    raw?.plantId ??
    raw?.animalId ??
    raw?.fungiId ??
    raw?.speciesId ??
    raw?.uuid ??
    null
  const name = raw?.name ?? raw?.chineseName ?? raw?.commonName ?? raw?.title ?? raw?.alias ?? '未知物种'
  const latinName = raw?.latinName ?? raw?.speciesNameLatin ?? raw?.scientificName ?? ''
  const family = raw?.family ?? raw?.familyName ?? ''
  const genus = raw?.genus ?? raw?.genusName ?? ''

  const urls: string[] = []
  const pushUrl = (value: unknown) => {
    if (typeof value === 'string') {
      const trimmed = value.trim()
      if (trimmed.length > 0) {
        urls.push(trimmed)
      }
    }
  }

  if (Array.isArray(raw?.images)) {
    raw.images.filter(Boolean).forEach((img: string) => pushUrl(img))
  }
  if (Array.isArray(raw?.gallery)) {
    raw.gallery.filter(Boolean).forEach((img: string) => pushUrl(img))
  } else if (typeof raw?.gallery === 'string') {
    raw.gallery.split(',').forEach((part: string) => pushUrl(part))
  }

  const mediaFields = [
    'imageUrl',
    'thumbnail',
    'cover',
    'flowerImageUrl',
    'wholeImageUrl',
    'leafImageUrl',
    'communityImageUrl',
    'rootImageUrl',
    'stemImageUrl',
    'fruitImageUrl',
    'appearanceImageUrl',
    'habitatImageUrl',
    'headImageUrl',
    'bodyImageUrl',
    'tailImageUrl'
  ]
  mediaFields.forEach((field) => pushUrl(raw?.[field]))

  const images = Array.from(new Set(urls))
  const imageUrl = images.length > 0 ? images[0] : raw?.imageUrl

  return {
    ...raw,
    id,
    type,
    name,
    latinName,
    family,
    genus,
    images,
    imageUrl
  }
}

async function fetch() {
  const params: any = { pageNo: pageNo.value, pageSize: pageSize.value }
  if (keyword.value) params.keyword = keyword.value
  if (familyId.value) params.familyId = familyId.value
  if (genusId.value) params.genusId = genusId.value
  if (active.value === 'animal' && classId.value) params.classId = classId.value
  let res
  if (isProtectedMode.value) {
    res = await getProtectedSpeciesPage({ ...params, type: active.value })
  } else {
    if (family.value) params.family = family.value
    if (genus.value) params.genus = genus.value
    if (
      keyword.value ||
      family.value ||
      genus.value ||
      familyId.value ||
      genusId.value ||
      (active.value === 'animal' && classId.value)
    ) {
      res = await searchSpecies({ ...params, type: active.value })
    } else if (active.value === 'plant') {
      res = await getPlants(params)
    } else if (active.value === 'animal') {
      res = await getAnimals(params)
    } else {
      res = await getFungi(params)
    }
  }
  const data = res.data?.data || res.data
  const rawList = data?.list || data?.records || data?.items || data || []
  const items = Array.isArray(rawList) ? rawList : []
  list.value = items.map((item: any) => normalizeItem(item, active.value))
  total.value = data?.total || 0
}
function onSearch() {
  pageNo.value = 1
  fetch()
}
async function loadFamilyOptions() {
  const res = await listFamilies(active.value)
  const data = res.data?.data || res.data || []
  familyOptions.value = Array.isArray(data) ? data : []
}
async function loadGenusOptions() {
  const res = await listGenus(active.value, { familyId: familyId.value })
  const data = res.data?.data || res.data || []
  genusOptions.value = Array.isArray(data) ? data : []
}
async function loadClassOptions() {
  if (active.value !== 'animal') return
  const res = await listClasses('animal')
  const data = res.data?.data || res.data || []
  classOptions.value = Array.isArray(data) ? data : []
}
function onFamilyChange() {
  genusId.value = undefined
  loadGenusOptions()
}
function onClassChange() {
  familyId.value = undefined
  genusId.value = undefined
  loadGenusOptions()
}
function onTabChange() {
  pageNo.value = 1
  const nextQuery: Record<string, any> = { ...route.query, type: active.value }
  router.replace({ path: route.path, query: nextQuery })
}
function onPageChange(p: number) {
  pageNo.value = p
  fetch()
}
watch(
  () => [route.query.type, route.query.protected],
  () => {
    syncActiveFromRoute()
    pageNo.value = 1
    if (isProtectedMode.value) {
      family.value = ''
      genus.value = ''
      familyId.value = undefined
      genusId.value = undefined
      classId.value = undefined
      familyOptions.value = []
      genusOptions.value = []
      classOptions.value = []
    }
    if (!isProtectedMode.value && active.value === 'animal') {
      loadClassOptions()
    }
    fetch()
  }
)

onMounted(() => {
  syncActiveFromRoute()
  if (isProtectedMode.value) {
    viewMode.value = 'cards'
  }
  loadFamilyOptions()
  if (active.value === 'animal') {
    loadClassOptions()
  }
  fetch()
})
</script>
<style scoped>
h2 {
  margin: 0 0 var(--space-6);
  font-size: var(--text-3xl);
  font-weight: 700;
  color: var(--text);
}

.filters {
  margin: 0 0 var(--space-4);
}

.tabs {
  margin-top: var(--space-4);
}

.row {
  margin-top: var(--space-4);
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: var(--space-6);
  padding-top: var(--space-6);
  border-top: 1px solid var(--border-light);
}

@media (max-width: 640px) {
  .row {
    margin-top: var(--space-3);
  }
}
</style>
