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
          <span>{{ row.chineseName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="学名" min-width="150">
        <template #default="{ row }">
          <span>{{ row.scientificName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="渔具渔法" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.gearMethod`" :rules="formRules.gearMethod" class="mb-0px!">
            <el-input v-model="row.gearMethod" placeholder="请输入渔具渔法" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="数量(尾)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.count`" :rules="formRules.count" class="mb-0px!">
            <el-input v-model="row.count" placeholder="请输入数量(尾)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="总重量(g)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.weightTotalG`" :rules="formRules.weightTotalG" class="mb-0px!">
            <el-input v-model="row.weightTotalG" placeholder="请输入总重量(g)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="标本号" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.specimenNo`" :rules="formRules.specimenNo" class="mb-0px!">
            <el-input v-model="row.specimenNo" placeholder="请输入标本号" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="全长(mm)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.lengthTotalMm`" :rules="formRules.lengthTotalMm" class="mb-0px!">
            <el-input v-model="row.lengthTotalMm" placeholder="请输入全长(mm)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="体长(mm)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.lengthBodyMm`" :rules="formRules.lengthBodyMm" class="mb-0px!">
            <el-input v-model="row.lengthBodyMm" placeholder="请输入体长(mm)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="个体体重(g)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.weightBodyG`" :rules="formRules.weightBodyG" class="mb-0px!">
            <el-input v-model="row.weightBodyG" placeholder="请输入个体体重(g)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="性别" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.sex`" :rules="formRules.sex" class="mb-0px!">
            <el-select v-model="row.sex" placeholder="请选择性别">
              <el-option label="雌" value="雌" />
              <el-option label="雄" value="雄" />
              <el-option label="部分或未知" value="部分或未知" />
            </el-select>
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="性腺成熟度(I-VI期)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.maturityStage`" :rules="formRules.maturityStage" class="mb-0px!">
            <el-input v-model="row.maturityStage" placeholder="请输入性腺成熟度(I-VI期)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="肠管充塞度(0-5级)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.intestineFullness`" :rules="formRules.intestineFullness" class="mb-0px!">
            <el-input v-model="row.intestineFullness" placeholder="请输入肠管充塞度(0-5级)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="标本照片文件名" min-width="200">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.photoFile`" :rules="formRules.photoFile" class="mb-0px!">
            <UploadFile v-model="row.photoFile" :file-type="['jpg','jpeg','png','gif','bmp','mp4','avi','mov','wmv']" :file-size="100" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="分子材料编号" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.dnaSampleCode`" :rules="formRules.dnaSampleCode" class="mb-0px!">
            <el-input v-model="row.dnaSampleCode" placeholder="请输入分子材料编号" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="备注" min-width="200">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.remark`" :rules="formRules.remark" class="mb-0px!">
            <el-input v-model="row.remark" placeholder="请输入备注" />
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
    <el-button @click="handleAdd" round>+ 添加鱼类监测-渔获物与生物学测量（表A）</el-button>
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
    if (query && query.trim()) {
      params.chineseName = query.trim()
    }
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
  if ((!row.familyName || !row.orderName) && selected.genusId) {
    try {
      const classification: any = await getClassification(selected.genusId)
      if (classification) {
        if (!row.familyName && classification.family) row.familyName = classification.family
        if (!row.orderName && classification.order) row.orderName = classification.order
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
      const res = await SurveyEventApi.getObsAdultCatchAListByEventId(val)
      res.forEach(item => {
        item.remarkMedia = item.remarkMedia || ''
        item.photoFile = item.photoFile || ''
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
    animalId: undefined,
    chineseName: undefined,
    scientificName: undefined,
    gearMethod: undefined,
    count: undefined,
    weightTotalG: undefined,
    specimenNo: undefined,
    lengthTotalMm: undefined,
    lengthBodyMm: undefined,
    weightBodyG: undefined,
    sex: undefined,
    maturityStage: undefined,
    intestineFullness: undefined,
    photoFile: undefined,
    dnaSampleCode: undefined,
    remark: undefined,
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