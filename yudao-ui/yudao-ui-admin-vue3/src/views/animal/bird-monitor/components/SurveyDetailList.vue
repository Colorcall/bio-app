<template>
  <div class="sub-table-wrap">
    <el-table v-loading="loading" :data="list" :stripe="true" :show-overflow-tooltip="true">
      <el-table-column label="记录ID" align="center" prop="id" width="80" />
      <el-table-column label="样方/线/点编号" align="center" prop="sampleCode" min-width="120" />
      <el-table-column label="生境类型" align="center" prop="habitatType" min-width="100" />
      <el-table-column label="人为干扰类型" align="center" prop="disturbanceType" min-width="110" />
      <el-table-column label="干扰强度" align="center" prop="disturbanceIntensity" width="90" />
      <el-table-column label="开始时间" align="center" prop="startTime" width="100" />
      <el-table-column label="结束时间" align="center" prop="endTime" width="100" />
      <el-table-column label="animal_ID" align="center" prop="animalId" min-width="100" />
      <el-table-column label="拉丁名" align="center" prop="latinName" min-width="120" />
      <el-table-column label="种名" align="center" prop="scientificName" min-width="100" />
      <el-table-column label="保护级别" align="center" prop="protectionLevel" min-width="90" />
      <el-table-column label="数量(成体)" align="center" prop="countAdult" width="90" />
      <el-table-column label="数量(幼体)" align="center" prop="countJuvenile" width="90" />
      <el-table-column label="距离信息" align="center" prop="distanceMeasure" min-width="90" />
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
    list.value = await monitorApi.getSurveyDetailListByEventId(props.eventId)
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
