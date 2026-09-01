<template>
  <div>
    <el-table v-loading="loading" :data="list" :stripe="true" :show-overflow-tooltip="true">
      <el-table-column label="记录ID" align="center" prop="id" width="80" />
      <el-table-column label="相机号" align="center" prop="cameraCode" min-width="100" />
      <el-table-column label="文件名" align="center" prop="fileName" min-width="120" />
      <el-table-column label="文件类型" align="center" prop="fileType" min-width="90" />
      <el-table-column label="拍摄时间" align="center" prop="shootTime" min-width="160" :formatter="dateFormatter" />
      <el-table-column label="animal_id" align="center" prop="animalId" min-width="100" />
      <el-table-column label="中文名" align="center" prop="chineseName" min-width="100" />
      <el-table-column label="学名" align="center" prop="scientificName" min-width="140" />
      <el-table-column label="数量" align="center" prop="count" width="70" />
      <el-table-column label="行为类型" align="center" prop="behaviorType" min-width="100" />
      <el-table-column label="是否有效" align="center" prop="isEffective" min-width="90" />
      <el-table-column label="附件预览" align="center" prop="attachmentUrls" min-width="150">
        <template #default="{ row }">
          <div v-if="row.attachmentUrls" class="flex items-center gap-2 justify-center">
            <template v-for="(url, index) in (row.attachmentUrls || '').split(',')" :key="index">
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
      <el-table-column label="备注" align="center" prop="notes" min-width="120" />
    </el-table>
  </div>
</template>
<script setup lang="ts">
import { dateFormatter } from '@/utils/formatTime'
import { mammalMonitorApi } from '@/api/animal/mammal-monitor'

const props = defineProps<{
  recordId?: number
}>()
const loading = ref(false)
const list = ref([])

const getList = async () => {
  loading.value = true
  try {
    list.value = await mammalMonitorApi.getMammalCameraTrapListByRecordId(props.recordId)
  } finally {
    loading.value = false
  }
}

const isImage = (url: string) => {
  if (!url) return false
  const imageExts = ['.jpg', '.jpeg', '.png', '.gif', '.bmp', '.webp']
  const isExt = imageExts.some(ext => url.toLowerCase().endsWith(ext))
  // 如果没有后缀，但由系统路径组成，也尝试渲染
  const isSystemFile = url.includes('/infra/file/') || url.includes('/get/')
  return isExt || isSystemFile
}

onMounted(() => {
  getList()
})
</script>
