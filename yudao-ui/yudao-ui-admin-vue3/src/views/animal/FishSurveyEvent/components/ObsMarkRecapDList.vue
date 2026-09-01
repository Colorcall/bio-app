<template>
  <!-- 列表 -->
  <div>
    <el-table v-loading="loading" :data="list" :stripe="true" :show-overflow-tooltip="true">
      <el-table-column label="记录ID" align="center" prop="id" min-width="80" />
      <el-table-column label="标记号/牌号" align="center" prop="tagCode" min-width="120" />
      <el-table-column label="类型：放流/回捕" align="center" prop="actionType" min-width="140" />
      <el-table-column label="animal_id" align="center" prop="animalId" min-width="100" />
      <el-table-column label="中文名" align="center" prop="chineseName" min-width="100" />
      <el-table-column label="学名" align="center" prop="scientificName" min-width="140" />
      <el-table-column label="标记放流尾数" align="center" prop="releaseCount" min-width="110" />
      <el-table-column label="放流时间" align="center" prop="releaseTime" min-width="180" :formatter="dateFormatter" />
      <el-table-column label="捕捞总尾数" align="center" prop="captureTotalCount" min-width="110" />
      <el-table-column label="捕捞时间" align="center" prop="captureTime" min-width="180" :formatter="dateFormatter" />
      <el-table-column label="捕捞中含标记鱼尾数" align="center" prop="recaptureMarkedCount" min-width="150" />
      <el-table-column label="备注" align="center" prop="notes" min-width="120" />
      <el-table-column label="备注附件" align="center" prop="remarkMedia" min-width="150">
        <template #default="{ row }">
          <div v-if="row.remarkMedia" class="flex gap-2 flex-wrap justify-center">
            <template v-for="(url, index) in row.remarkMedia.split(',').filter(Boolean)" :key="index">
              <el-image
                v-if="['.jpg', '.jpeg', '.png', '.gif', '.bmp'].some(ext => url.toLowerCase().endsWith(ext))"
                :src="url"
                :preview-src-list="row.remarkMedia.split(',').filter(Boolean)"
                style="width: 40px; height: 40px; border-radius: 4px;"
                fit="cover"
                preview-teleported
              />
              <el-link v-else :href="url" target="_blank" type="primary">查看</el-link>
            </template>
          </div>
        </template>
      </el-table-column>
      <el-table-column
        label="创建时间"
        align="center"
        prop="createTime"
        :formatter="dateFormatter"
        width="180px"
      />
    </el-table>
  </div>
</template>
<script setup lang="ts">
import { dateFormatter } from '@/utils/formatTime'
import { SurveyEventApi } from '@/api/animal/Fishmonitor'

const { t } = useI18n() // 国际化
const message = useMessage() // 消息弹窗

const props = defineProps<{
  eventId?: number // 关联主表ID(fish_survey_event.id)（主表的关联字段）
  refreshToken?: number
}>()
const loading = ref(false) // 列表的加载中
const list = ref([]) // 列表的数据

/** 查询列表 */
const getList = async () => {
  loading.value = true
  try {
    list.value = await SurveyEventApi.getObsMarkRecapDListByEventId(props.eventId)
  } finally {
    loading.value = false
  }
}

/** 搜索按钮操作 */
const handleQuery = () => {
  getList()
}

watch(
  () => [props.eventId, props.refreshToken],
  ([eventId]) => {
    if (!eventId) {
      list.value = []
      return
    }
    getList()
  },
  { immediate: true }
)
</script>