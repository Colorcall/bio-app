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
      <el-table-column label="成体数量" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.countAdult`" :rules="formRules.countAdult" class="mb-0px!">
            <el-input v-model="row.countAdult" placeholder="请输入成体数量" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="亚成体数量" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.countSubadult`" :rules="formRules.countSubadult" class="mb-0px!">
            <el-input v-model="row.countSubadult" placeholder="请输入亚成体数量" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="幼体数量" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.countLarva`" :rules="formRules.countLarva" class="mb-0px!">
            <el-input v-model="row.countLarva" placeholder="请输入幼体数量" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="蝌蚪数量" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.countTadpole`" :rules="formRules.countTadpole" class="mb-0px!">
            <el-input v-model="row.countTadpole" placeholder="请输入蝌蚪数量" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="卵数量" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.countEgg`" :rules="formRules.countEgg" class="mb-0px!">
            <el-input v-model="row.countEgg" placeholder="请输入卵数量" />
          </el-form-item>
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
      <el-table-column label="体长(cm)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.bodyLengthCm`" :rules="formRules.bodyLengthCm" class="mb-0px!">
            <el-input v-model="row.bodyLengthCm" placeholder="请输入体长(cm)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="体重(g)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.bodyWeightG`" :rules="formRules.bodyWeightG" class="mb-0px!">
            <el-input v-model="row.bodyWeightG" placeholder="请输入体重(g)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="具体生境" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.microHabitat`" :rules="formRules.microHabitat" class="mb-0px!">
            <el-input v-model="row.microHabitat" placeholder="请输入具体生境" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="行为类型" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.behaviorType`" :rules="formRules.behaviorType" class="mb-0px!">
            <el-input v-model="row.behaviorType" placeholder="请输入行为类型" />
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
    <el-button @click="handleAdd" round>+ 添加两栖动物监测-常规观测记录（表A）</el-button>
  </el-row>
</template>
<script setup lang="ts">
import { SurveyEventApi } from '@/api/animal/Amphib-monitor'
import { getAnimalPage } from '@/api/bio/species/animal'
import { getClassification } from '@/api/bio/taxonomy/classification'

const props = defineProps<{
  eventId?: number // 关联主表ID(amphib_survey_event.id)（主表的关联字段）
}>()
const formLoading = ref(false) // 表单的加载中
const formData = ref<any[]>([])
const formRules = reactive({
  countAdult: [{ required: true, message: '成体数量不能为空', trigger: 'blur' }],
  countSubadult: [{ required: true, message: '亚成体数量不能为空', trigger: 'blur' }],
  countLarva: [{ required: true, message: '幼体数量不能为空', trigger: 'blur' }],
  countTadpole: [{ required: true, message: '蝌蚪数量不能为空', trigger: 'blur' }],
  countEgg: [{ required: true, message: '卵数量不能为空', trigger: 'blur' }]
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
      const res = await SurveyEventApi.getObsGeneralAListByEventId(val)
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
    countAdult: undefined,
    countSubadult: undefined,
    countLarva: undefined,
    countTadpole: undefined,
    countEgg: undefined,
    sex: undefined,
    bodyLengthCm: undefined,
    bodyWeightG: undefined,
    microHabitat: undefined,
    behaviorType: undefined,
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