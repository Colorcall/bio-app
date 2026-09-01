<template>
  <div class="sub-table-wrap">
    <el-table v-loading="loading" :data="list" :stripe="true" :show-overflow-tooltip="true">
      <el-table-column label="记录ID" align="center" prop="id" width="80" />
      <el-table-column label="样点编号" align="center" prop="samplePointCode" min-width="100" />
      <el-table-column label="相机编号" align="center" prop="cameraCode" min-width="100" />
      <el-table-column label="安放日期" align="center" prop="setupDate" min-width="100" />
      <el-table-column label="回收日期" align="center" prop="retrievalDate" min-width="100" />
      <el-table-column label="相机状态" align="center" prop="cameraStatus" width="100" />
      <el-table-column label="照片/视频" align="center" prop="mediaSequence" min-width="150">
        <template #default="{ row }">
          <div v-if="row.mediaSequence" class="flex items-center gap-2 justify-center">
            <template v-for="(url, index) in (row.mediaSequence || '').split(',')" :key="index">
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
      <el-table-column label="拍摄日期" align="center" prop="captureDate" min-width="100" />
      <el-table-column label="拍摄时间" align="center" prop="captureTime" width="100" />
      <el-table-column label="animal_ID" align="center" prop="animalId" min-width="100" />
      <el-table-column label="拉丁名" align="center" prop="latinName" min-width="120" />
      <el-table-column label="种名" align="center" prop="scientificName" min-width="100" />
      <el-table-column label="数量" align="center" prop="count" width="70" />
      <el-table-column label="行为类型" align="center" prop="behaviorType" min-width="90" />
    </el-table>
  </div>
</template>
<script setup lang="ts">
import { ref, watch } from 'vue'
import { monitorApi } from '@/api/animal/bird-monitor'

const props = defineProps<{
  eventId?: number
}>()
const loading = ref(false)
const list = ref([])

const getList = async () => {
  if (!props.eventId) {
    list.value = []
    return
  }
  loading.value = true
  try {
    list.value = await monitorApi.getCameraTrapRecordListByEventId(props.eventId)
  } finally {
    loading.value = false
  }
}

const isImage = (url: string) => {
  if (!url) return false
  const imageExts = ['.jpg', '.jpeg', '.png', '.gif', '.bmp', '.webp']
  const isExt = imageExts.some(ext => url.toLowerCase().endsWith(ext))
  // 如果没有后缀，但包含 image 关键字或者是文件系统获取接口，也尝试作为图片显示
  const isSystemFile = url.includes('/infra/file/') || url.includes('/get/')
  return isExt || isSystemFile
}

watch(
  () => props.eventId,
  () => {
    getList()
  },
  { immediate: true }
)
</script>
