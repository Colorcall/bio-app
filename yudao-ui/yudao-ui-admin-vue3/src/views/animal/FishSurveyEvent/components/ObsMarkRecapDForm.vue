<template>
  <el-form
    ref="formRef"
    :model="formData"
    :rules="formRules"
    v-loading="formLoading"
    label-width="0px"
    :inline-message="true"
  >
    <el-table :data="formData" class="-mt-10px">
      <el-table-column label="序号" type="index" width="100" />
       <el-table-column label="标记号/牌号" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.tagCode`" :rules="formRules.tagCode" class="mb-0px!">
            <el-input v-model="row.tagCode" placeholder="请输入标记号/牌号" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="类型：放流/回捕" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.actionType`" :rules="formRules.actionType" class="mb-0px!">
            <el-select v-model="row.actionType" placeholder="请选择类型：放流/回捕">
                <el-option label="放流" value="放流" />
                <el-option label="回捕" value="回捕" />
            </el-select>
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="animal_id" min-width="200">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.animalId`" :rules="formRules.animalId" class="mb-0px!">
            <el-select
              v-model="row.animalId"
              filterable
              remote
              clearable
              placeholder="请选择动物"
              :remote-method="fetchAnimalOptions"
              :loading="animalLoading"
              @change="onAnimalChange(row)"
            >
              <el-option
                v-for="item in animalOptions"
                :key="item.animalId"
                :label="`${item.chineseName || ''} (${item.animalId})`"
                :value="item.animalId"
              />
            </el-select>
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="中文名" min-width="150">
        <template #default="{ row }">
          <span>{{ row.chineseName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="学名" min-width="150">
        <template #default="{ row }">
          <span>{{ row.scientificName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="标记放流尾数" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.releaseCount`" class="mb-0px!">
            <el-input v-model="row.releaseCount" placeholder="请输入标记放流尾数" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="放流时间" min-width="180">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.releaseTime`" class="mb-0px!">
            <el-date-picker v-model="row.releaseTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="请选择放流时间" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="捕捞总尾数" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.captureTotalCount`" class="mb-0px!">
            <el-input v-model="row.captureTotalCount" placeholder="请输入捕捞总尾数" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="捕捞时间" min-width="180">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.captureTime`" class="mb-0px!">
            <el-date-picker v-model="row.captureTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="请选择捕捞时间" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="捕捞中含标记鱼尾数" min-width="180">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.recaptureMarkedCount`" class="mb-0px!">
            <el-input v-model="row.recaptureMarkedCount" placeholder="请输入捕捞中含标记鱼尾数" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="备注" min-width="200">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.notes`" :rules="formRules.notes" class="mb-0px!">
            <el-input v-model="row.notes" placeholder="请输入备注" />
            <UploadFile v-model="row.remarkMedia" :file-type="['jpg','jpeg','png','gif','bmp','mp4','avi','mov','wmv']" :file-size="100" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column align="center" fixed="right" label="操作" width="60">
        <template #default="{ $index }">
          <el-button @click="handleDelete($index)" link>—</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-form>
  <el-row justify="center" class="mt-3">
    <el-button @click="handleAdd" round>+ 添加鱼类监测-标记重捕（表D）</el-button>
  </el-row>
</template>
<script setup lang="ts">
import { SurveyEventApi } from '@/api/animal/Fishmonitor'
import { getAnimalPage } from '@/api/bio/species/animal'
import { getClassification } from '@/api/bio/taxonomy/classification'

const props = defineProps<{
  eventId?: number // 关联主表ID(fish_survey_event.id)（主表的关联字段）
}>()
const formLoading = ref(false) // 表单的加载中
const formData = ref([])
const formRules = reactive({
  eventId: [{ required: true, message: '关联主表ID(fish_survey_event.id)不能为空', trigger: 'blur' }]
})
const formRef = ref() // 表单 Ref
const animalOptions = ref<any[]>([])
const animalLoading = ref(false)

const fetchAnimalOptions = async (query: string) => {
  animalLoading.value = true
  try {
    const params: any = { pageNo: 1, pageSize: 20 }
    if (query && query.trim()) params.chineseName = query.trim()
    const res: any = await getAnimalPage(params)
    animalOptions.value = res && Array.isArray(res.list) ? res.list : []
  } finally {
    animalLoading.value = false
  }
}

const onAnimalChange = async (row: any) => {
  const selected = animalOptions.value.find((item) => item.animalId === row.animalId)
  if (!selected) return
  row.chineseName = selected.chineseName
  row.scientificName = selected.speciesNameLatin
  if (selected.genusId) {
    try {
      const classification: any = await getClassification(selected.genusId)
      if (classification) {
        if (classification.family) row.familyName = classification.family
        if (classification.order) row.orderName = classification.order
      }
    } catch (error) {}
  }
}

/** 监听主表的关联字段的变化，加载对应的子表数据 */
watch(
  () => props.eventId,
  async (val) => {
    // 1. 重置表单
    formData.value = []
    // 2. val 非空，则加载数据
    if (!val) {
      return;
    }
    try {
      formLoading.value = true
      const res = await SurveyEventApi.getObsMarkRecapDListByEventId(val)
      res.forEach(item => {
        item.remarkMedia = item.remarkMedia || ''
      })
      formData.value = res
    } finally {
      formLoading.value = false
    }
  },
  { immediate: true }
)

/** 新增按钮操作 */
const handleAdd = () => {
  const row = {
    id: undefined,
    eventId: undefined,
    tagCode: undefined,
    actionType: undefined,
    animalId: undefined,
    chineseName: undefined,
    scientificName: undefined,
    releaseCount: undefined,
    releaseTime: undefined,
    captureTotalCount: undefined,
    captureTime: undefined,
    recaptureMarkedCount: undefined,
    notes: undefined,
    remarkMedia: ''
  }
  row.eventId = props.eventId
  formData.value.push(row)
}

/** 删除按钮操作 */
const handleDelete = (index) => {
  formData.value.splice(index, 1)
}

/** 表单校验 */
const validate = () => {
  return formRef.value.validate()
}

/** 表单值 */
const getData = () => {
  return formData.value
}

defineExpose({ validate, getData })
</script>