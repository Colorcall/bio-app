<template>
  <div class="sub-table-wrap">
    <el-table v-loading="loading" :data="list" :stripe="true" :show-overflow-tooltip="true">
      <el-table-column label="记录ID" align="center" prop="id" width="80" />
      <el-table-column label="采集编号" align="center" prop="collectionCode" min-width="100" />
      <el-table-column label="采集方式" align="center" prop="collectionMethod" min-width="100" />
      <el-table-column label="animal_ID" align="center" prop="animalId" min-width="100" />
      <el-table-column label="拉丁名" align="center" prop="latinName" min-width="120" />
      <el-table-column label="种名" align="center" prop="scientificName" min-width="100" />
      <el-table-column label="性别" align="center" prop="sex" width="70" />
      <el-table-column label="成幼" align="center" prop="ageClass" width="70" />
      <el-table-column label="体重(g)" align="center" prop="weightG" width="80" />
      <el-table-column label="全长(cm)" align="center" prop="totalLengthCm" width="90" />
      <el-table-column label="尾长(cm)" align="center" prop="tailLengthCm" width="90" />
      <el-table-column label="翅长(cm)" align="center" prop="wingLengthCm" width="90" />
      <el-table-column label="跗跖长(cm)" align="center" prop="tarsusLengthCm" width="100" />
      <el-table-column label="喙长(cm)" align="center" prop="billLengthCm" width="90" />
      <el-table-column label="虹膜颜色" align="center" prop="irisColor" min-width="90" />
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
    list.value = await monitorApi.getMeasurementListByEventId(props.eventId)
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
