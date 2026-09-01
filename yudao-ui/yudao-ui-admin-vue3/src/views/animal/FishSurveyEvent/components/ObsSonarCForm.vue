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
       <el-table-column label="探测时间点" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.timePoint`" :rules="formRules.timePoint" class="mb-0px!">
            <el-input v-model="row.timePoint" placeholder="请输入探测时间点" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="终点纬度" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.latEnd`" :rules="formRules.latEnd" class="mb-0px!">
            <el-input v-model="row.latEnd" placeholder="请输入终点纬度" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="终点经度" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.lonEnd`" :rules="formRules.lonEnd" class="mb-0px!">
            <el-input v-model="row.lonEnd" placeholder="请输入终点经度" />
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
      <el-table-column label="探测宽度(m)" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.detectWidthM`" :rules="formRules.detectWidthM" class="mb-0px!">
            <el-input v-model="row.detectWidthM" placeholder="请输入探测宽度(m)" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="探测到的信号/尾数" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.fishCountEcho`" :rules="formRules.fishCountEcho" class="mb-0px!">
            <el-input v-model="row.fishCountEcho" placeholder="请输入探测到的信号/尾数" />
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
    <el-button @click="handleAdd" round>+ 添加鱼类监测-声呐探测（表C）</el-button>
  </el-row>
</template>
<script setup lang="ts">
import { SurveyEventApi } from '@/api/animal/Fishmonitor'

const props = defineProps<{
  eventId?: number // 关联主表ID(fish_survey_event.id)（主表的关联字段）
}>()
const formLoading = ref(false) // 表单的加载中
const formData = ref([])
const formRules = reactive({
  eventId: [{ required: true, message: '关联主表ID(fish_survey_event.id)不能为空', trigger: 'blur' }]
})
const formRef = ref() // 表单 Ref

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
      const res = await SurveyEventApi.getObsSonarCListByEventId(val)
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
    timePoint: undefined,
    latEnd: undefined,
    lonEnd: undefined,
    waterDepthM: undefined,
    detectWidthM: undefined,
    fishCountEcho: undefined,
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