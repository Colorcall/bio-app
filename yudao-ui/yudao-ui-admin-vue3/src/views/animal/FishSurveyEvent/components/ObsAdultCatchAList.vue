<template>
  <!-- 列表 -->
  <div>
    <el-table v-loading="loading" :data="list" :stripe="true" :show-overflow-tooltip="true">
      <el-table-column label="记录ID" align="center" prop="id" min-width="80" />
      <el-table-column label="animal_id" align="center" prop="animalId" min-width="100" />
      <el-table-column label="中文名" align="center" prop="chineseName" min-width="100" />
      <el-table-column label="学名" align="center" prop="scientificName" min-width="140" />
      <el-table-column label="渔具渔法" align="center" prop="gearMethod" min-width="100" />
      <el-table-column label="数量(尾)" align="center" prop="count" min-width="90" />
      <el-table-column label="总重量(g)" align="center" prop="weightTotalG" min-width="100" />
      <el-table-column label="标本号" align="center" prop="specimenNo" min-width="100" />
      <el-table-column label="全长(mm)" align="center" prop="lengthTotalMm" min-width="90" />
      <el-table-column label="体长(mm)" align="center" prop="lengthBodyMm" min-width="90" />
      <el-table-column label="个体体重(g)" align="center" prop="weightBodyG" min-width="110" />
      <el-table-column label="性别" align="center" prop="sex" min-width="70" />
      <el-table-column label="性腺成熟度(I-VI期)" align="center" prop="maturityStage" min-width="160" />
      <el-table-column label="肠管充塞度(0-5级)" align="center" prop="intestineFullness" min-width="150" />
      <el-table-column label="标本照片文件名" align="center" prop="photoFile" min-width="150">
        <template #default="{ row }">
          <div v-if="row.photoFile" class="flex gap-2 flex-wrap justify-center">
            <template v-for="(url, index) in row.photoFile.split(',').filter(Boolean)" :key="index">
              <el-image
                v-if="['.jpg', '.jpeg', '.png', '.gif', '.bmp'].some(ext => url.toLowerCase().endsWith(ext))"
                :src="url"
                :preview-src-list="row.photoFile.split(',').filter(Boolean)"
                style="width: 40px; height: 40px; border-radius: 4px;"
                fit="cover"
                preview-teleported
              />
              <el-link v-else :href="url" target="_blank" type="primary">查看</el-link>
            </template>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="分子材料编号" align="center" prop="dnaSampleCode" min-width="120" />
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
    list.value = await SurveyEventApi.getObsAdultCatchAListByEventId(props.eventId)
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