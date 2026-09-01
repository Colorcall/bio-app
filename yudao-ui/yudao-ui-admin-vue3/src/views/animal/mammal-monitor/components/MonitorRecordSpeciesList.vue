<template>
  <div>
    <el-table v-loading="loading" :data="list" :stripe="true" :show-overflow-tooltip="true">
      <el-table-column label="记录ID" align="center" prop="id" width="80" />
      <el-table-column label="animal_ID" align="center" prop="animalId" min-width="100" />
      <el-table-column label="物种名" align="center" prop="speciesName" min-width="120" />
      <el-table-column label="数量" align="center" prop="individualCount" width="80" />
      <el-table-column label="痕迹类型" align="center" prop="traceType" min-width="100" />
      <el-table-column label="痕迹数量" align="center" prop="traceCount" width="90" />
      <el-table-column label="样线起点海拔" align="center" prop="coordinateElevationStartPointSpline" min-width="120" />
      <el-table-column label="样线终点海拔" align="center" prop="coordinateElevationEndPointSpline" min-width="120" />
      <el-table-column label="沿样线长度/m" align="center" prop="lengthAlongSample" min-width="110" />
      <el-table-column label="坡度" align="center" prop="slope" width="80" />
      <el-table-column label="坡向" align="center" prop="slopeOrientation" width="80" />
      <el-table-column label="坡位" align="center" prop="slopePosition" width="80" />
      <el-table-column label="优势树种" align="center" prop="dominantTreeSpecies" min-width="100" />
      <el-table-column label="森林年龄" align="center" prop="forestAge" min-width="90" />
      <el-table-column label="透视度" align="center" prop="perspective" width="80" />
      <el-table-column label="备注" align="center" prop="remarks" min-width="120" />
      <el-table-column label="备注照片/视频" align="center" prop="remarkMedia" min-width="120">
        <template #default="{ row }">
          <div v-if="row.remarkMedia" class="flex items-center gap-2 justify-center">
            <template v-for="(url, index) in (row.remarkMedia || '').split(',')" :key="index">
              <el-image
                v-if="url && isImage(url)"
                :src="url"
                :preview-src-list="[url]"
                class="w-30px h-30px rounded"
                fit="cover"
                preview-teleported
              />
              <el-link
                v-else-if="url"
                :href="url"
                target="_blank"
                type="primary"
                icon="ep:document"
                :underline="false"
              />
            </template>
          </div>
          <span v-else>—</span>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>
<script setup lang="ts">
import { mammalMonitorApi } from '@/api/animal/mammal-monitor'

const props = defineProps<{
  recordId?: number
}>()
const loading = ref(false)
const list = ref([])

const getList = async () => {
  loading.value = true
  try {
    list.value = await mammalMonitorApi.getMonitorRecordSpeciesListByRecordId(props.recordId)
  } finally {
    loading.value = false
  }
}

const isImage = (url: string) => {
  if (!url) return false
  const imageExts = ['.jpg', '.jpeg', '.png', '.gif', '.bmp', '.webp']
  const isExt = imageExts.some(ext => url.toLowerCase().endsWith(ext))
  const isSystemFile = url.includes('/infra/file/') || url.includes('/get/')
  return isExt || isSystemFile
}

onMounted(() => {
  getList()
})
</script>
