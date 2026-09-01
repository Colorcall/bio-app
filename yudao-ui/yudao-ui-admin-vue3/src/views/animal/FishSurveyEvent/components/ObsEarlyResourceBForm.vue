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
       <el-table-column label="采样位点" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.sectionPosition`" :rules="formRules.sectionPosition" class="mb-0px!">
            <el-input v-model="row.sectionPosition" placeholder="请输入采样位点" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="水层" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.waterLayer`" :rules="formRules.waterLayer" class="mb-0px!">
            <el-input v-model="row.waterLayer" placeholder="请输入水层" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="水深(m)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.waterDepthM`" :rules="formRules.waterDepthM" class="mb-0px!">
            <el-input v-model="row.waterDepthM" placeholder="请输入水深(m)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="网口流速(m/s)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.flowVelocityMS`" :rules="formRules.flowVelocityMS" class="mb-0px!">
            <el-input v-model="row.flowVelocityMS" placeholder="请输入网口流速(m/s)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="网口倾角(°)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.netAngleDeg`" :rules="formRules.netAngleDeg" class="mb-0px!">
            <el-input v-model="row.netAngleDeg" placeholder="请输入网口倾角(°)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="采样持续时间(min)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.durationMin`" :rules="formRules.durationMin" class="mb-0px!">
            <el-input v-model="row.durationMin" placeholder="请输入采样持续时间(min)" />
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
      <el-table-column label="鱼卵数" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.eggCount`" :rules="formRules.eggCount" class="mb-0px!">
            <el-input v-model="row.eggCount" placeholder="请输入鱼卵数" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="仔鱼数" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.larvaCount`" :rules="formRules.larvaCount" class="mb-0px!">
            <el-input v-model="row.larvaCount" placeholder="请输入仔鱼数" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="稚鱼数" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.juvenileCount`" :rules="formRules.juvenileCount" class="mb-0px!">
            <el-input v-model="row.juvenileCount" placeholder="请输入稚鱼数" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="发育期描述" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.devStage`" :rules="formRules.devStage" class="mb-0px!">
            <el-input v-model="row.devStage" placeholder="请输入发育期描述" />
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
    <el-button @click="handleAdd" round>+ 添加鱼类监测-早期资源（鱼卵仔鱼，表B）</el-button>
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
  eventId: [{ required: true, message: '关联主表ID(fish_survey_event.id)不能为空', trigger: 'blur' }],
  eggCount: [{ required: true, message: '鱼卵数不能为空', trigger: 'blur' }],
  larvaCount: [{ required: true, message: '仔鱼数不能为空', trigger: 'blur' }],
  juvenileCount: [{ required: true, message: '稚鱼数不能为空', trigger: 'blur' }]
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
      const res = await SurveyEventApi.getObsEarlyResourceBListByEventId(val)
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
    sectionPosition: undefined,
    waterLayer: undefined,
    waterDepthM: undefined,
    flowVelocityMS: undefined,
    netAngleDeg: undefined,
    durationMin: undefined,
    animalId: undefined,
    chineseName: undefined,
    scientificName: undefined,
    eggCount: undefined,
    larvaCount: undefined,
    juvenileCount: undefined,
    devStage: undefined,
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