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
          <span>{{ row.speciesCn || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="学名" min-width="150">
        <template #default="{ row }">
          <span>{{ row.speciesSci || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="性别" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.sex`" :rules="formRules.sex" class="mb-0px!">
            <el-select v-model="row.sex" placeholder="请选择性别">
              <el-option label="雌" value="雌" />
              <el-option label="雄" value="雄" />
              <el-option label="未知" value="未知" />
            </el-select>
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="标记号" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.markId`" :rules="formRules.markId" class="mb-0px!">
            <el-input v-model="row.markId" placeholder="请输入标记号" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="生境类型" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.habitatType`" :rules="formRules.habitatType" class="mb-0px!">
            <el-input v-model="row.habitatType" placeholder="请输入生境类型" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="是否重捕(0否1是)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.isRecapture`" :rules="formRules.isRecapture" class="mb-0px!">
            <el-radio-group v-model="row.isRecapture">
                <el-radio value="0">否</el-radio>
                <el-radio value="1">是</el-radio>
            </el-radio-group>
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="重捕时间" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.recapTime`" :rules="formRules.recapTime" class="mb-0px!">
            <el-time-picker v-model="row.recapTime" value-format="HH:mm:ss" placeholder="选择重捕时间" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="重捕-标记号" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.recapMarkId`" :rules="formRules.recapMarkId" class="mb-0px!">
            <el-input v-model="row.recapMarkId" placeholder="请输入重捕-标记号" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="重捕-生境" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.recapHabitat`" :rules="formRules.recapHabitat" class="mb-0px!">
            <el-input v-model="row.recapHabitat" placeholder="请输入重捕-生境" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="备注" min-width="150">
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
    <el-button @click="handleAdd" round>+ 添加爬行动物监测-标记重捕记录（表B）</el-button>
  </el-row>
</template>
<script setup lang="ts">
import { SurveyEventApi } from '@/api/animal/Reptilemonitor'
import { getAnimalPage } from '@/api/bio/species/animal'
import { getClassification } from '@/api/bio/taxonomy/classification'

const props = defineProps<{
  eventId?: number // 关联主表ID(reptile_survey_event.id)（主表的关联字段）
}>()
const formLoading = ref(false) // 表单的加载中
const formData = ref<any[]>([])
const formRules = reactive({
  isRecapture: [{ required: true, message: '是否重捕(0否1是)不能为空', trigger: 'blur' }]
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
  row.speciesCn = selected.chineseName
  row.speciesSci = selected.speciesNameLatin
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
      const res = await SurveyEventApi.getObsRecaptureBListByEventId(val)
      res.forEach(item => { item.remarkMedia = item.remarkMedia || '' })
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
    eventId: props.eventId,
    animalId: undefined,
    speciesCn: undefined,
    speciesSci: undefined,
    sex: undefined,
    markId: undefined,
    habitatType: undefined,
    isRecapture: undefined,
    recapTime: undefined,
    recapMarkId: undefined,
    recapHabitat: undefined,
    notes: undefined,
    remarkMedia: ''
  }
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