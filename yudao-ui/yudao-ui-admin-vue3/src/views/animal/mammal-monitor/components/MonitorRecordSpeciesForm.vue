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
      size="small"
      border
      stripe
      style="width: 100%"
      empty-text="暂无物种明细，请点击下方添加"
    >
      <el-table-column label="序号" type="index" width="80" align="center" />
      <el-table-column label="animal_ID" min-width="200">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.animalId`" :rules="formRules.animalId" class="mb-0px!">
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
      <el-table-column label="物种名" min-width="160">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.speciesName`" :rules="formRules.speciesName" class="mb-0px!">
            <el-input v-model="row.speciesName" placeholder="请输入物种名" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="数量" min-width="120">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.individualCount`" class="mb-0px!">
            <el-input v-model="row.individualCount" placeholder="请输入数量" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="样线起点海拔" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.coordinateElevationStartPointSpline`" :rules="formRules.coordinateElevationStartPointSpline" class="mb-0px!">
            <el-input v-model="row.coordinateElevationStartPointSpline" placeholder="请输入样线起点海拔" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="样线终点海拔" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.coordinateElevationEndPointSpline`" :rules="formRules.coordinateElevationEndPointSpline" class="mb-0px!">
            <el-input v-model="row.coordinateElevationEndPointSpline" placeholder="请输入样线终点海拔" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="沿样线长度/m" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.lengthAlongSample`" :rules="formRules.lengthAlongSample" class="mb-0px!">
            <el-input v-model="row.lengthAlongSample" placeholder="请输入沿样线长度/m" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="痕迹类型" min-width="180">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.traceType`" class="mb-0px!">
            <el-select
              v-model="row.traceType"
              placeholder="请选择痕迹类型"
              filterable
              allow-create
              default-first-option
            >
              <el-option
                v-for="item in traceTypeOptions"
                :key="item"
                :label="item"
                :value="item"
              />
            </el-select>
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="痕迹数量" min-width="120">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.traceCount`" class="mb-0px!">
            <el-input v-model="row.traceCount" placeholder="请输入痕迹数量" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="坡度" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.slope`" :rules="formRules.slope" class="mb-0px!">
            <el-input v-model="row.slope" placeholder="请输入坡度" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="坡向" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.slopeOrientation`" :rules="formRules.slopeOrientation" class="mb-0px!">
            <el-input v-model="row.slopeOrientation" placeholder="请输入坡向" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="坡位" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.slopePosition`" :rules="formRules.slopePosition" class="mb-0px!">
            <el-input v-model="row.slopePosition" placeholder="请输入坡位" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="优势树种" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.dominantTreeSpecies`" :rules="formRules.dominantTreeSpecies" class="mb-0px!">
            <el-input v-model="row.dominantTreeSpecies" placeholder="请输入优势树种" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="森林年龄" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.forestAge`" :rules="formRules.forestAge" class="mb-0px!">
            <el-input v-model="row.forestAge" placeholder="请输入森林年龄" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="透视度" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.perspective`" :rules="formRules.perspective" class="mb-0px!">
            <el-input v-model="row.perspective" placeholder="请输入透视度" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="备注" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.remarks`" :rules="formRules.remarks" class="mb-0px!">
            <el-input v-model="row.remarks" placeholder="请输入备注" />
          </el-form-item>
          <div class="mt-4px">
            <UploadFile v-model="row.remarkMedia" :file-type="['jpg','jpeg','png','gif','bmp','mp4','avi','mov','wmv','pdf','doc','docx']" :file-size="100" :limit="5" />
          </div>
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
    <el-button @click="handleAdd" round>+ 添加物种明细</el-button>
  </el-row>
</template>

<script setup lang="ts">
import { UploadFile } from '@/components/UploadFile'
import { mammalMonitorApi } from '@/api/animal/mammal-monitor'
import { getAnimalPage } from '@/api/bio/species/animal'

const props = defineProps<{
  // 关联主表ID(monitor_record_main.id)（主表的关联字段）
  recordId?: number | null
}>()
const formLoading = ref(false) // 表单的加载中
const formData = ref([])
const formRules = reactive({
  recordId: [{ required: true, message: '关联主表ID(monitor_record_main.id)不能为空', trigger: 'blur' }]
})
const formRef = ref() // 表单 Ref
const animalOptions = ref<any[]>([])
const animalLoading = ref(false)
const traceTypeOptions = ['粪便', '足迹链', '巢穴', '其他']

const fetchAnimalOptions = async (query: string) => {
  animalLoading.value = true
  try {
    const params: any = {
      pageNo: 1,
      pageSize: 20
    }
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
  if (!row) {
    return
  }
  // 清空 animalId 时，同步清空物种名
  if (!row.animalId) {
    row.speciesName = undefined
    return
  }
  const selected = animalOptions.value.find((item) => item.animalId === row.animalId)
  if (selected && selected.chineseName) {
    row.speciesName = selected.chineseName
  }
}

/** 监听主表的关联字段的变化，加载对应的子表数据 */
watch(
  () => props.recordId,
  async (val) => {
    // 1. 重置表单
    formData.value = []
    // 2. val 非空，则加载数据
    if (!val) {
      return;
    }
    try {
      formLoading.value = true
      formData.value = await mammalMonitorApi.getMonitorRecordSpeciesListByRecordId(val)
      formData.value.forEach((row: any) => {
        if (!row.remarkMedia) row.remarkMedia = ''
      })
    } finally {
      formLoading.value = false
    }
  },
  { immediate: true }
)

/** 新增按钮操作 */
const handleAdd = () => {
  const row: any = {
    id: undefined,
    recordId: props.recordId ?? undefined,
    speciesName: undefined,
    animalId: undefined,
    individualCount: undefined,
    traceCount: undefined,
    coordinateElevationStartPointSpline: undefined,
    coordinateElevationEndPointSpline: undefined,
    lengthAlongSample: undefined,
    traceType: undefined,
    slope: undefined,
    slopeOrientation: undefined,
    slopePosition: undefined,
    dominantTreeSpecies: undefined,
    forestAge: undefined,
    perspective: undefined,
    remarks: undefined,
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