<template>
  <Dialog :title="dialogTitle" v-model="dialogVisible" width="600px">
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="120px"
      v-loading="formLoading"
    >
      <el-form-item label="地点" prop="location">
        <el-input v-model="formData.location" placeholder="请输入地点" />
      </el-form-item>
      <el-form-item label="监测年度" prop="monitorYear">
        <el-input-number v-model="formData.monitorYear" :min="2000" :max="2100" style="width:100%" />
      </el-form-item>
      
      <el-divider content-position="left">基础监测数据</el-divider>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="总巢数" prop="totalNests">
            <el-input-number v-model="formData.totalNests" :min="0" style="width:100%" @change="handleCalculation" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="营巢数" prop="activeNests">
            <el-input-number v-model="formData.activeNests" :min="0" style="width:100%" @change="handleCalculation" />
          </el-form-item>
        </el-col>
      </el-row>
      
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="营巢率(%)">
            <el-input v-model="formData.nestingRate" disabled>
              <template #append>%</template>
            </el-input>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="幼鸟数" prop="chickCount">
            <el-input-number v-model="formData.chickCount" :min="0" style="width:100%" @change="handleCalculation" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item label="巢均幼鸟">
        <el-input v-model="formData.avgChicksPerNest" disabled />
      </el-form-item>

      <el-divider content-position="left">冬季补充数据</el-divider>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="冬季补充" prop="winterSupplement">
            <el-input-number v-model="formData.winterSupplement" :min="0" style="width:100%" @change="handleCalculation" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="冬季营巢数" prop="winterActiveNests">
            <el-input-number v-model="formData.winterActiveNests" :min="0" style="width:100%" @change="handleCalculation" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-divider content-position="left">累计统计数据</el-divider>
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="累计总巢数">
            <el-input v-model="formData.totalCumulativeNests" disabled />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="累计总营巢">
            <el-input v-model="formData.totalCumulativeActive" disabled />
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="总营巢率(%)">
        <el-input v-model="formData.totalNestingRate" disabled>
          <template #append>%</template>
        </el-input>
      </el-form-item>

      <el-divider />
      <el-form-item label="备注" prop="notes">
        <el-input v-model="formData.notes" type="textarea" placeholder="请输入备注" />
      </el-form-item>
      <el-form-item label="附件" prop="attachmentUrls">
        <FileUpload v-model="formData.attachmentUrls" :file-type="['doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'txt', 'pdf', 'png', 'jpg', 'jpeg', 'gif', 'mp4', 'avi', 'mov']" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取 消</el-button>
      <el-button :disabled="formLoading" type="primary" @click="submitForm">确 定</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import { BirdNestApi, BirdNestVO } from '@/api/animal/birdnest'
import { UploadFile as FileUpload } from '@/components/UploadFile'

/** 鸟巢监测统计 表单 */
defineOptions({ name: 'BirdNestForm' })

const { t } = useI18n() // 国际化
const message = useMessage() // 消息弹窗

const dialogVisible = ref(false) // 弹窗的是否展示
const dialogTitle = ref('') // 弹窗的标题
const formLoading = ref(false) // 表单的加载中
const formType = ref('') // 表单的类型
const formData = ref({
  id: undefined,
  location: undefined,
  monitorYear: new Date().getFullYear(),
  totalNests: 0,
  activeNests: 0,
  nestingRate: undefined,
  chickCount: 0,
  avgChicksPerNest: undefined,
  winterSupplement: 0,
  winterActiveNests: 0,
  totalCumulativeNests: 0,
  totalCumulativeActive: 0,
  totalNestingRate: undefined,
  notes: undefined,
  attachmentUrls: [],
})
const formRules = reactive({
  location: [{ required: true, message: '地点不能为空', trigger: 'blur' }],
  monitorYear: [{ required: true, message: '监测年度不能为空', trigger: 'blur' }],
  totalNests: [{ required: true, message: '总巢数不能为空', trigger: 'blur' }],
  activeNests: [{ required: true, message: '营巢数不能为空', trigger: 'blur' }],
})
const formRef = ref() // 表单 ref

/** 自动计算逻辑 */
const handleCalculation = () => {
  const d = formData.value
  
  // 1. 营巢率
  if (d.totalNests > 0) {
    d.nestingRate = ((d.activeNests / d.totalNests) * 100).toFixed(2)
  } else {
    d.nestingRate = '0.00'
  }

  // 2. 巢均幼鸟
  if (d.activeNests > 0) {
    d.avgChicksPerNest = (d.chickCount / d.activeNests).toFixed(1)
  } else {
    d.avgChicksPerNest = '0.0'
  }

  // 3. 累计
  d.totalCumulativeNests = (d.totalNests || 0) + (d.winterSupplement || 0)
  d.totalCumulativeActive = (d.activeNests || 0) + (d.winterActiveNests || 0)

  // 4. 总营巢率
  if (d.totalCumulativeNests > 0) {
    d.totalNestingRate = ((d.totalCumulativeActive / d.totalCumulativeNests) * 100).toFixed(2)
  } else {
    d.totalNestingRate = '0.00'
  }
}

/** 打开弹窗 */
const open = async (type: string, id?: number) => {
  dialogVisible.value = true
  dialogTitle.value = t('action.' + type)
  formType.value = type
  resetForm()
  if (id) {
    formLoading.value = true
    try {
      formData.value = await BirdNestApi.getBirdNest(id)
    } finally {
      formLoading.value = false
    }
  }
}
defineExpose({ open }) // 提供 open 方法，用于打开弹窗

/** 提交表单 */
const emit = defineEmits(['success'])
const submitForm = async () => {
  await formRef.value.validate()
  formLoading.value = true
  try {
    const data = formData.value as unknown as BirdNestVO
    if (formType.value === 'create') {
      await BirdNestApi.createBirdNest(data)
      message.success(t('common.createSuccess'))
    } else {
      await BirdNestApi.updateBirdNest(data)
      message.success(t('common.updateSuccess'))
    }
    dialogVisible.value = false
    emit('success')
  } finally {
    formLoading.value = false
  }
}

/** 重置表单 */
const resetForm = () => {
  formData.value = {
    id: undefined,
    location: undefined,
    monitorYear: new Date().getFullYear(),
    totalNests: 0,
    activeNests: 0,
    nestingRate: undefined,
    chickCount: 0,
    avgChicksPerNest: undefined,
    winterSupplement: 0,
    winterActiveNests: 0,
    totalCumulativeNests: 0,
    totalCumulativeActive: 0,
    totalNestingRate: undefined,
    notes: undefined,
    attachmentUrls: [],
  }
  formRef.value?.resetFields()
}
</script>
