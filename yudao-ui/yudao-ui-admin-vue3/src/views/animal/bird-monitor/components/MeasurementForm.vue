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
      empty-text="暂无鸟体测量数据，请点击下方添加"
    >
      <el-table-column label="序号" type="index" width="100" />
       <el-table-column label="采集编号" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.collectionCode`" :rules="formRules.collectionCode" class="mb-0px!">
            <el-input v-model="row.collectionCode" placeholder="请输入采集编号" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="采集方式" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.collectionMethod`" :rules="formRules.collectionMethod" class="mb-0px!">
            <el-input v-model="row.collectionMethod" placeholder="请输入采集方式" />
          </el-form-item>
        </template>
      </el-table-column>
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
      <el-table-column label="拉丁名" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.latinName`" :rules="formRules.latinName" class="mb-0px!">
            <el-input v-model="row.latinName" placeholder="请输入拉丁名" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="种名" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.scientificName`" :rules="formRules.scientificName" class="mb-0px!">
            <el-input v-model="row.scientificName" placeholder="请输入种名" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="性别" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.sex`" :rules="formRules.sex" class="mb-0px!">
            <el-radio-group v-model="row.sex">
              <el-radio label="雄">雄</el-radio>
              <el-radio label="雌">雌</el-radio>
              <el-radio label="不明">不明</el-radio>
            </el-radio-group>
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="成幼" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.ageClass`" :rules="formRules.ageClass" class="mb-0px!">
            <el-input v-model="row.ageClass" placeholder="请输入成幼" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="体重 (g)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.weightG`" :rules="formRules.weightG" class="mb-0px!">
            <el-input v-model="row.weightG" placeholder="请输入体重 (g)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="全长 (cm)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.totalLengthCm`" :rules="formRules.totalLengthCm" class="mb-0px!">
            <el-input v-model="row.totalLengthCm" placeholder="请输入全长 (cm)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="尾长 (cm)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.tailLengthCm`" :rules="formRules.tailLengthCm" class="mb-0px!">
            <el-input v-model="row.tailLengthCm" placeholder="请输入尾长 (cm)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="翅长 (cm)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.wingLengthCm`" :rules="formRules.wingLengthCm" class="mb-0px!">
            <el-input v-model="row.wingLengthCm" placeholder="请输入翅长 (cm)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="跗跖长 (cm)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.tarsusLengthCm`" :rules="formRules.tarsusLengthCm" class="mb-0px!">
            <el-input v-model="row.tarsusLengthCm" placeholder="请输入跗跖长 (cm)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="喙长 (cm)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.billLengthCm`" :rules="formRules.billLengthCm" class="mb-0px!">
            <el-input v-model="row.billLengthCm" placeholder="请输入喙长 (cm)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="虹膜颜色" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.irisColor`" :rules="formRules.irisColor" class="mb-0px!">
            <el-input v-model="row.irisColor" placeholder="请输入虹膜颜色" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column align="center" fixed="right" label="操作" width="80">
        <template #default="{ $index }">
          <el-button @click="handleDelete($index)" link type="danger" class="btn-table-delete">
            <Icon icon="ep:delete" />
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-form>
  <div class="add-row-action mt-4" @click="handleAdd">
    <div class="add-row-btn">
      <Icon icon="ep:plus" class="add-icon" />
      <span>添加新的鸟体测量数据行</span>
    </div>
  </div>
</template>
<script setup lang="ts">
import { monitorApi } from '@/api/animal/bird-monitor'
import { getAnimalPage } from '@/api/bio/species/animal'
import { getClassification } from '@/api/bio/taxonomy/classification'

const props = defineProps<{
  // 关联主表ID(bird_observation_event.id)（主表的关联字段）
  eventId?: number | null
}>()
const formLoading = ref(false) // 表单的加载中
const formData = ref([])
const formRules = reactive({
  eventId: [{ required: true, message: '关联主表ID(bird_observation_event.id)不能为空', trigger: 'blur' }]
})
const formRef = ref() // 表单 Ref
const animalOptions = ref<any[]>([])
const animalLoading = ref(false)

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

const onAnimalChange = async (row: any) => {
  const selected = animalOptions.value.find((item) => item.animalId === row.animalId)
  if (!selected) return
  // 拉丁名、种名、科、目自动回填
  row.latinName = selected.speciesNameLatin
  row.scientificName = selected.chineseName
  row.familyName = selected.familyName
  row.orderName = selected.orderName

  // 如果科、目为空，则根据属ID从分类信息中补全
  if ((!row.familyName || !row.orderName) && selected.genusId) {
    try {
      const classification: any = await getClassification(selected.genusId)
      if (classification) {
        if (!row.familyName && classification.family) {
          row.familyName = classification.family
        }
        if (!row.orderName && classification.order) {
          row.orderName = classification.order
        }
      }
    } catch (error) {
      // 忽略分类加载错误，避免影响主流程
    }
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
      formData.value = await monitorApi.getMeasurementListByEventId(val)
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
    eventId: props.eventId ?? undefined,
    collectionCode: undefined,
    collectionMethod: undefined,
    latinName: undefined,
    scientificName: undefined,
    animalId: undefined,
    familyName: undefined,
    orderName: undefined,
    sex: undefined,
    ageClass: undefined,
    weightG: undefined,
    totalLengthCm: undefined,
    tailLengthCm: undefined,
    wingLengthCm: undefined,
    tarsusLengthCm: undefined,
    billLengthCm: undefined,
    irisColor: undefined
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

<style lang="scss" scoped>
// 精致无边框表格单元输入框 (Premium Borderless In-Table Inputs)
:deep(.el-table) {
  border-radius: 12px;
  overflow: hidden;
  border: 1px solid #e2e8f0;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.02);

  th.el-table__cell {
    background-color: #f8fafc !important;
    color: #475569 !important;
    font-weight: 600;
    height: 40px;
    border-bottom: 1px solid #e2e8f0;
  }

  td.el-table__cell {
    padding: 6px 8px !important;
  }
}

// 无边框输入效果
:deep(.el-input__wrapper),
:deep(.el-select .el-input__wrapper) {
  background-color: transparent !important;
  box-shadow: none !important;
  border-bottom: 1px dashed #cbd5e1;
  border-radius: 0px !important;
  padding: 0 4px !important;
  transition: all 0.2s ease;

  &:hover {
    border-bottom-color: #94a3b8;
  }

  &.is-active, &:focus-within {
    border-bottom: 2px solid #4f46e5 !important;
    border-bottom-color: #4f46e5 !important;
  }
}

// 单选框组在表格中居中精致显示
:deep(.el-radio-group) {
  display: flex;
  justify-content: center;
  gap: 8px;
}

:deep(.el-radio) {
  margin-right: 0;
  color: #475569;
  
  .el-radio__label {
    font-size: 13px;
    padding-left: 4px;
  }
}

// 精致添加交互行
.add-row-action {
  width: 100%;
  border: 2px dashed #cbd5e1;
  background-color: #f8fafc;
  border-radius: 12px;
  padding: 12px;
  text-align: center;
  cursor: pointer;
  transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);

  &:hover {
    border-color: #4f46e5;
    background-color: rgba(79, 70, 229, 0.02);
    
    .add-row-btn {
      color: #4f46e5;
      
      .add-icon {
        transform: scale(1.15) rotate(90deg);
      }
    }
  }

  .add-row-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    color: #64748b;
    font-weight: 600;
    font-size: 14px;
    transition: all 0.2s ease;
    
    .add-icon {
      font-size: 16px;
      transition: all 0.25s ease;
    }
  }
}

// 表格内删除按钮
.btn-table-delete {
  color: #94a3b8 !important;
  font-size: 16px !important;
  transition: all 0.2s ease !important;
  
  &:hover {
    color: #ef4444 !important;
    transform: scale(1.1);
  }
}
</style>