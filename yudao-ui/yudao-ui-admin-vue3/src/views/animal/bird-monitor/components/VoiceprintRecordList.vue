<template>
  <div class="sub-table-wrap">
    <el-table v-loading="loading" :data="list" :stripe="true" :show-overflow-tooltip="true">
      <el-table-column label="记录ID" align="center" prop="id" width="80" />
      <el-table-column label="录音编号" align="center" prop="recordingCode" min-width="120" />
      <el-table-column label="录音文件" align="center" prop="recordingUrl" min-width="160">
        <template #default="{ row }">
          <div v-if="row.recordingUrl" class="flex items-center gap-2 justify-center flex-wrap">
            <template v-for="(url, index) in (row.recordingUrl || '').split(',')" :key="index">
              <audio
                v-if="url"
                :src="url"
                controls
                preload="none"
                style="height: 28px; max-width: 220px;"
              ></audio>
            </template>
          </div>
          <span v-else>—</span>
        </template>
      </el-table-column>
      <el-table-column label="录音时长(s)" align="center" prop="recordingDurationSec" width="110" />
      <el-table-column label="录音日期" align="center" prop="recordDate" min-width="110" />
      <el-table-column label="录音时间" align="center" prop="recordTime" width="110" />
      <el-table-column label="animal_ID" align="center" prop="animalId" min-width="100" />
      <el-table-column label="拉丁名" align="center" prop="latinName" min-width="130" />
      <el-table-column label="种名" align="center" prop="scientificName" min-width="110" />
      <el-table-column label="科" align="center" prop="familyName" min-width="90" />
      <el-table-column label="目" align="center" prop="orderName" min-width="90" />
      <el-table-column label="行为类型" align="center" prop="behaviorType" min-width="100" />
      <el-table-column label="数量" align="center" prop="count" width="70" />
      <el-table-column label="设备型号" align="center" prop="deviceModel" min-width="130" />
      <el-table-column label="备注" align="center" prop="notes" min-width="160" />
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
    list.value = await monitorApi.getVoiceprintRecordListByEventId(props.eventId)
  } finally {
    loading.value = false
  }
}

watch(
  () => props.eventId,
  () => {
    getList()
  },
  { immediate: true }
)
</script>
