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
       <el-table-column label="相机号" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.cameraCode`" :rules="formRules.cameraCode" class="mb-0px!">
            <el-input v-model="row.cameraCode" placeholder="请输入相机号" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="文件名" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.fileName`" :rules="formRules.fileName" class="mb-0px!">
            <el-input v-model="row.fileName" placeholder="请输入文件名" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="文件类型" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.fileType`" :rules="formRules.fileType" class="mb-0px!">
            <el-input v-model="row.fileType" placeholder="请输入文件类型" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="创建时间/拍摄时间" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.shootTime`" :rules="formRules.shootTime" class="mb-0px!">
            <el-date-picker
              v-model="row.shootTime"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="选择创建时间/拍摄时间"
            />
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
      <el-table-column label="数量" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.count`" :rules="formRules.count" class="mb-0px!">
            <el-input v-model="row.count" placeholder="请输入数量" />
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
      <el-table-column label="是否有效" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.isEffective`" :rules="formRules.isEffective" class="mb-0px!">
            <el-input v-model="row.isEffective" placeholder="请输入是否有效" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="备注" min-width="200">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.notes`" :rules="formRules.notes" class="mb-0px!">
            <el-input v-model="row.notes" type="textarea" :rows="2" placeholder="请输入备注" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="附件" min-width="280">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.attachmentUrls`" :rules="formRules.attachmentUrls" class="mb-0px!">
            <UploadFile v-model="row.attachmentUrls" :file-type="['jpg','jpeg','png','gif','bmp','mp4','avi','mov','wmv']" :file-size="100" :limit="5" />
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
    <el-button @click="handleAdd" round>+ 添加爬行动物监测-红外相机记录（表C）</el-button>
  </el-row>
</template>
<script setup lang="ts">
import { SurveyEventApi } from '@/api/animal/Reptilemonitor'
import { getAnimalPage } from '@/api/bio/species/animal'
import { getClassification } from '@/api/bio/taxonomy/classification'
import { UploadFile } from '@/components/UploadFile'

const props = defineProps<{
  eventId?: number // 关联主表ID(reptile_survey_event.id)（主表的关联字段）
}>()
const formLoading = ref(false) // 表单的加载中
const formData = ref<any[]>([])
const formRules = reactive({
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
      const res = await SurveyEventApi.getCameraTrapCListByEventId(val)
      res.forEach(item => {
        item.remarkMedia = item.remarkMedia || ''
        item.attachmentUrls = item.attachmentUrls || ''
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
    eventId: props.eventId,
    cameraCode: undefined,
    fileName: undefined,
    fileType: undefined,
    shootTime: undefined,
    animalId: undefined,
    chineseName: undefined,
    scientificName: undefined,
    count: undefined,
    behaviorType: undefined,
    isEffective: undefined,
    notes: undefined,
    remarkMedia: '',
    attachmentUrls: ''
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
  return formData.value.map((row: any) => ({
    ...row,
    attachmentUrls: Array.isArray(row.attachmentUrls)
      ? row.attachmentUrls.join(',')
      : (row.attachmentUrls ?? '')
  }))
}

defineExpose({ validate, getData })
</script>