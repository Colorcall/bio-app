<template>
  <!-- 列表 -->
  <div>
    <el-table v-loading="loading" :data="list" :stripe="true" :show-overflow-tooltip="true">
      <el-table-column label="记录ID" align="center" prop="id" min-width="80" />
      <el-table-column label="探测时间点" align="center" prop="timePoint" min-width="110" />
      <el-table-column label="终点纬度" align="center" prop="latEnd" min-width="100" />
      <el-table-column label="终点经度" align="center" prop="lonEnd" min-width="100" />
      <el-table-column label="水深(m)" align="center" prop="waterDepthM" min-width="90" />
      <el-table-column label="探测宽度(m)" align="center" prop="detectWidthM" min-width="110" />
      <el-table-column label="探测到的信号/尾数" align="center" prop="fishCountEcho" min-width="160" />
      <el-table-column label="备注" align="center" prop="remark" min-width="120" />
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
    list.value = await SurveyEventApi.getObsSonarCListByEventId(props.eventId)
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