<template>
  <el-form
    ref="formRef"
    :model="formData"
    :rules="formRules"
    v-loading="formLoading"
    label-width="0px"
    :inline-message="true"
  >
    <el-table
      :data="formData"
      class="-mt-10px"
      border
      stripe
      style="width: 100%"
      empty-text="暂无红外相机记录，请点击下方【添加】"
    >
      <el-table-column label="序号" type="index" width="70" align="center" />
      <el-table-column label="相机号" min-width="130">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.cameraCode`" class="mb-0px!">
            <el-input v-model="row.cameraCode" placeholder="请输入相机号" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="文件名" min-width="130">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.fileName`" class="mb-0px!">
            <el-input v-model="row.fileName" placeholder="请输入文件名" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="文件类型" min-width="120">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.fileType`" class="mb-0px!">
            <el-select v-model="row.fileType" placeholder="请选择" clearable>
              <el-option label="照片" value="照片" />
              <el-option label="视频" value="视频" />
            </el-select>
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="拍摄时间" min-width="190">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.shootTime`" class="mb-0px!">
            <el-date-picker
              v-model="row.shootTime"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="选择拍摄时间"
              style="width: 100%"
            />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="animal_ID" min-width="200">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.animalId`" class="mb-0px!">
            <el-select
              v-model="row.animalId"
              filterable
              remote
              clearable
              placeholder="请选择 animal_ID"
              :remote-method="fetchAnimalOptions"
              :loading="animalLoading"
              @change="handleAnimalChange(row)"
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
      <el-table-column label="中文名" min-width="120">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.chineseName`" class="mb-0px!">
            <el-input v-model="row.chineseName" placeholder="中文名" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="学名" min-width="140">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.scientificName`" class="mb-0px!">
            <el-input v-model="row.scientificName" placeholder="学名" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="数量" min-width="90">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.count`" class="mb-0px!">
            <el-input v-model="row.count" placeholder="数量" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="行为类型" min-width="130">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.behaviorType`" class="mb-0px!">
            <el-select v-model="row.behaviorType" placeholder="请选择" clearable filterable allow-create>
              <el-option label="觅食" value="觅食" />
              <el-option label="行走" value="行走" />
              <el-option label="休息" value="休息" />
              <el-option label="警戒" value="警戒" />
              <el-option label="其他" value="其他" />
            </el-select>
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="是否有效" min-width="100">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.isEffective`" class="mb-0px!">
            <el-select v-model="row.isEffective" placeholder="请选择" clearable>
              <el-option label="是" value="是" />
              <el-option label="否" value="否" />
            </el-select>
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="备注" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.notes`" class="mb-0px!">
            <el-input v-model="row.notes" placeholder="请输入备注" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="附件" min-width="280">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.attachmentUrls`" class="mb-0px!">
            <UploadFile v-model="row.attachmentUrls" :file-type="['jpg','jpeg','png','gif','bmp','mp4','avi','mov','wmv']" :file-size="100" :limit="5" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column align="center" fixed="right" label="操作" width="70">
        <template #default="{ $index }">
          <el-button type="danger" link @click="handleDelete($index)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-form>
  <el-row justify="center" class="mt-3">
    <el-button @click="handleAdd" round>+ 添加红外相机记录</el-button>
  </el-row>
</template>
<script setup lang="ts">
import { mammalMonitorApi } from '@/api/animal/mammal-monitor'
import { getAnimalPage } from '@/api/bio/species/animal'
import { UploadFile } from '@/components/UploadFile'

const props = defineProps<{
  recordId?: number | null
}>()
const formLoading = ref(false)
const formData = ref<any[]>([])
const formRules = reactive({})
const formRef = ref()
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

const handleAnimalChange = (row: any) => {
  if (!row || !row.animalId) {
    row.chineseName = undefined
    row.scientificName = undefined
    return
  }
  const selected = animalOptions.value.find((item) => item.animalId === row.animalId)
  if (selected) {
    row.chineseName = selected.chineseName || undefined
    row.scientificName = selected.latinName || undefined
  }
}

watch(
  () => props.recordId,
  async (val) => {
    formData.value = []
    if (!val) return
    try {
      formLoading.value = true
      formData.value = await mammalMonitorApi.getMammalCameraTrapListByRecordId(val)
      formData.value.forEach((row: any) => {
        if (!row.attachmentUrls) row.attachmentUrls = ''
      })
    } finally {
      formLoading.value = false
    }
  },
  { immediate: true }
)

const handleAdd = () => {
  formData.value.push({
    id: undefined,
    recordId: props.recordId ?? undefined,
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
    attachmentUrls: ''
  })
}

const handleDelete = (index) => {
  formData.value.splice(index, 1)
}

const validate = () => {
  return formRef.value.validate()
}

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
