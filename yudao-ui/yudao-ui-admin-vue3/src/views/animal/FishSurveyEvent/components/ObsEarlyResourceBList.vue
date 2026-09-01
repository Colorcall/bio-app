<template>
  <!-- 列表 -->
  <div>
    <el-table v-loading="loading" :data="list" :stripe="true" :show-overflow-tooltip="true">
      <el-table-column label="记录ID" align="center" prop="id" min-width="80" />
      <el-table-column label="采样位点" align="center" prop="sectionPosition" min-width="100" />
      <el-table-column label="水层" align="center" prop="waterLayer" min-width="80" />
      <el-table-column label="水深(m)" align="center" prop="waterDepthM" min-width="90" />
      <el-table-column label="网口流速(m/s)" align="center" prop="flowVelocityMS" min-width="130" />
      <el-table-column label="网口倾角(°)" align="center" prop="netAngleDeg" min-width="110" />
      <el-table-column label="采样持续时间(min)" align="center" prop="durationMin" min-width="150" />
      <el-table-column label="animal_id" align="center" prop="animalId" min-width="100" />
      <el-table-column label="中文名" align="center" prop="chineseName" min-width="100" />
      <el-table-column label="学名" align="center" prop="scientificName" min-width="140" />
      <el-table-column label="鱼卵数" align="center" prop="eggCount" min-width="80" />
      <el-table-column label="仔鱼数" align="center" prop="larvaCount" min-width="80" />
      <el-table-column label="稚鱼数" align="center" prop="juvenileCount" min-width="80" />
      <el-table-column label="发育期描述" align="center" prop="devStage" min-width="110" />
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
    list.value = await SurveyEventApi.getObsEarlyResourceBListByEventId(props.eventId)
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