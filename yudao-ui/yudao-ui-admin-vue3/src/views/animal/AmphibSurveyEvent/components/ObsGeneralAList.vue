<template>
  <!-- 列表 -->
  <ContentWrap>
    <el-table v-loading="loading" :data="list" :stripe="true" :show-overflow-tooltip="true">
      <el-table-column label="记录ID" align="center" prop="id" min-width="80" />
      <el-table-column label="animal_id" align="center" prop="animalId" min-width="100" />
      <el-table-column label="中文名" align="center" prop="speciesCn" min-width="100" />
      <el-table-column label="学名" align="center" prop="speciesSci" min-width="140" />
      <el-table-column label="成体数量" align="center" prop="countAdult" min-width="90" />
      <el-table-column label="亚成体数量" align="center" prop="countSubadult" min-width="110" />
      <el-table-column label="幼体数量" align="center" prop="countLarva" min-width="90" />
      <el-table-column label="蚌蚪数量" align="center" prop="countTadpole" min-width="90" />
      <el-table-column label="卵数量" align="center" prop="countEgg" min-width="80" />
      <el-table-column label="性别" align="center" prop="sex" min-width="70" />
      <el-table-column label="体长(cm)" align="center" prop="bodyLengthCm" min-width="90" />
      <el-table-column label="体重(g)" align="center" prop="bodyWeightG" min-width="90" />
      <el-table-column label="具体生境" align="center" prop="microHabitat" min-width="100" />
      <el-table-column label="行为类型" align="center" prop="behaviorType" min-width="100" />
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
  </ContentWrap>
</template>
<script setup lang="ts">
import { dateFormatter } from '@/utils/formatTime'
import { SurveyEventApi } from '@/api/animal/Amphib-monitor'

const { t } = useI18n() // 国际化
const message = useMessage() // 消息弹窗

const props = defineProps<{
  eventId?: number // 关联主表ID(amphib_survey_event.id)（主表的关联字段）
}>()
const loading = ref(false) // 列表的加载中
const list = ref([]) // 列表的数据

/** 查询列表 */
const getList = async () => {
  loading.value = true
  try {
    list.value = await SurveyEventApi.getObsGeneralAListByEventId(props.eventId)
  } finally {
    loading.value = false
  }
}

/** 搜索按钮操作 */
const handleQuery = () => {
  getList()
}

/** 初始化 **/
onMounted(() => {
  getList()
})
</script>