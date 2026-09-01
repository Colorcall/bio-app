<template>
  <Dialog :title="dialogTitle" v-model="dialogVisible" width="80%" :scroll="true" maxHeight="600px">
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="110px"
      v-loading="formLoading"
      class="survey-form"
    >
      <!-- ========== 基本信息 ========== -->
      <div class="section-card">
        <div class="section-header">
          <Icon icon="ep:document" class="section-icon" /><span>基本信息</span>
        </div>
        <div class="section-body">
          <el-row :gutter="24">
            <el-col :span="12">
              <el-form-item label="调查活动编号" prop="reportId">
                <el-input v-model="formData.reportId" placeholder="请输入调查活动编号" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="日期" prop="eventDate">
                <el-date-picker v-model="formData.eventDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" class="!w-full" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="观测/记录者" prop="observer">
                <el-input v-model="formData.observer" placeholder="请输入观测/记录者" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="观测目标" prop="observationGoal">
                <el-input v-model="formData.observationGoal" placeholder="请输入观测目标" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="调查类型" prop="observationMethod">
                <el-select v-model="formData.observationMethod" placeholder="请选择调查类型" clearable class="!w-full">
                  <el-option label="样点观测" value="样点观测" />
                  <el-option label="样线观测" value="样线观测" />
                  <el-option label="分区观测" value="分区观测" />
                  <el-option label="鸟体测量" value="鸟体测量" />
                  <el-option label="红外相机记录" value="红外相机记录" />
                  <el-option label="声纹记录" value="声纹记录" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>

      <!-- ========== 位置信息 ========== -->
      <div class="section-card">
        <div class="section-header">
          <Icon icon="ep:location" class="section-icon" /><span>位置信息</span>
        </div>
        <div class="section-body">
          <el-row :gutter="24">
            <el-col :span="12">
              <el-form-item label="地点名称" prop="locationName">
                <el-input v-model="formData.locationName" placeholder="请输入地点名称" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="海拔(m)" prop="altitude">
                <el-input v-model="formData.altitude" placeholder="请输入海拔" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="经度" prop="longitude">
                <el-input v-model="formData.longitude" placeholder="请输入经度" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="纬度" prop="latitude">
                <el-input v-model="formData.latitude" placeholder="请输入纬度" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>

      <!-- ========== 环境参数 ========== -->
      <div class="section-card">
        <div class="section-header">
          <Icon icon="ep:cloudy" class="section-icon" /><span>环境参数</span>
        </div>
        <div class="section-body">
          <el-row :gutter="24">
            <el-col :span="12">
              <el-form-item label="天气" prop="weather">
                <el-input v-model="formData.weather" placeholder="请输入天气" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="温度(℃)" prop="temperature">
                <el-input v-model="formData.temperature" placeholder="请输入温度" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>

      <!-- ========== 备注与附件 ========== -->
      <div class="section-card">
        <div class="section-header">
          <Icon icon="ep:paperclip" class="section-icon" /><span>备注与附件</span>
        </div>
        <div class="section-body">
          <el-row :gutter="24">
            <el-col :span="24">
              <el-form-item label="备注" prop="notes">
                <el-input v-model="formData.notes" type="textarea" :rows="3" placeholder="请输入备注" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="附件" prop="attachmentUrls">
                <UploadFile v-model="formData.attachmentUrls" :file-type="['jpg','jpeg','png','gif','bmp','mp4','avi','mov','wmv','pdf','doc','docx']" :file-size="100" :limit="10" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>
      </div>
    </el-form>
    <!-- 子表的表单 -->
    <div class="sub-tabs-container">
      <el-tabs v-model="subTabsName" class="sub-tabs premium-sub-tabs">
        <el-tab-pane label="鸟体测量数据" name="measurement" :disabled="formData.observationMethod !== '鸟体测量'">
          <template #label>
            <span class="tab-label-custom">
              <Icon icon="ep:expand" class="tab-icon-small" /> 鸟体测量数据
            </span>
          </template>
          <MeasurementForm ref="measurementFormRef" :event-id="formData.id" />
        </el-tab-pane>
        <el-tab-pane label="样点/样线/分区观测细节" name="surveyDetail" :disabled="!['样点观测','样线观测','分区观测'].includes(formData.observationMethod)">
          <template #label>
            <span class="tab-label-custom">
              <Icon icon="ep:grid" class="tab-icon-small" /> 观测细节
            </span>
          </template>
          <SurveyDetailForm ref="surveyDetailFormRef" :event-id="formData.id" />
        </el-tab-pane>
        <el-tab-pane label="红外相机记录" name="cameraTrapRecord" :disabled="formData.observationMethod !== '红外相机记录'">
          <template #label>
            <span class="tab-label-custom">
              <Icon icon="ep:video-camera" class="tab-icon-small" /> 红外相机记录
            </span>
          </template>
          <CameraTrapRecordForm ref="cameraTrapRecordFormRef" :event-id="formData.id" />
        </el-tab-pane>
        <el-tab-pane label="声纹记录" name="voiceprintRecord" :disabled="formData.observationMethod !== '声纹记录'">
          <template #label>
            <span class="tab-label-custom">
              <Icon icon="ep:microphone" class="tab-icon-small" /> 声纹记录
            </span>
          </template>
          <VoiceprintRecordForm ref="voiceprintRecordFormRef" :event-id="formData.id" />
        </el-tab-pane>
      </el-tabs>
    </div>
    <template #footer>
      <div class="dialog-footer premium-dialog-footer">
        <el-button @click="submitForm" type="primary" class="premium-confirm-btn" :disabled="formLoading">确 定</el-button>
        <el-button @click="dialogVisible = false" class="premium-cancel-btn">取 消</el-button>
      </div>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import { monitorApi, monitorVO } from '@/api/animal/bird-monitor'
import MeasurementForm from './components/MeasurementForm.vue'
import SurveyDetailForm from './components/SurveyDetailForm.vue'
import CameraTrapRecordForm from './components/CameraTrapRecordForm.vue'
import VoiceprintRecordForm from './components/VoiceprintRecordForm.vue'
import { UploadFile } from '@/components/UploadFile'

/** 鸟类监测 表单 */
defineOptions({ name: 'BirdMonitorForm' })

const { t } = useI18n() // 国际化
const message = useMessage() // 消息弹窗

const dialogVisible = ref(false) // 弹窗的是否展示
const dialogTitle = ref('') // 弹窗的标题
const formLoading = ref(false) // 表单的加载中：1）修改时的数据加载；2）提交的按钮禁用
const formType = ref('') // 表单的类型：create - 新增；update - 修改
const formData = ref({
  id: undefined,
  eventDate: undefined,
  observer: undefined,
  locationName: undefined,
  longitude: undefined,
  latitude: undefined,
  altitude: undefined,
  weather: undefined,
  temperature: undefined,
  observationGoal: undefined,
  observationMethod: undefined,
  reportId: undefined,
  notes: undefined,
  attachmentUrls: ''
})
const formRules = reactive({
  eventDate: [{ required: true, message: '日期不能为空', trigger: 'blur' }]
})
const formRef = ref() // 表单 Ref

/** 子表的表单 */
const subTabsName = ref('measurement')
const measurementFormRef = ref()
const surveyDetailFormRef = ref()
const cameraTrapRecordFormRef = ref()
const voiceprintRecordFormRef = ref()

const normalizeUploadValue = (value: unknown): string => {
  if (Array.isArray(value)) {
    return value.filter(Boolean).join(',')
  }
  return typeof value === 'string' ? value : ''
}

const normalizeUploadFields = (data: any) => {
  data.attachmentUrls = normalizeUploadValue(data.attachmentUrls)
  data.cameraTrapRecords?.forEach((item: any) => {
    item.mediaSequence = normalizeUploadValue(item.mediaSequence)
  })
  data.voiceprintRecords?.forEach((item: any) => {
    item.recordingUrl = normalizeUploadValue(item.recordingUrl)
  })
}

// 监听调查类型变化，自动切换子表tab
watch(
  () => formData.value.observationMethod,
  (val) => {
    if (val === '鸟体测量') {
      subTabsName.value = 'measurement'
    } else if (['样点观测','样线观测','分区观测'].includes(val)) {
      subTabsName.value = 'surveyDetail'
    } else if (val === '红外相机记录') {
      subTabsName.value = 'cameraTrapRecord'
    } else if (val === '声纹记录') {
      subTabsName.value = 'voiceprintRecord'
    }
  }
)

/** 打开弹窗 */
const open = async (type: string, id?: number) => {
  dialogVisible.value = true
  dialogTitle.value = t('action.' + type)
  formType.value = type
  resetForm()
  // 修改时，设置数据
  if (id) {
    formLoading.value = true
    try {
      formData.value = await monitorApi.getmonitor(id)
    } finally {
      formLoading.value = false
    }
  }
}
defineExpose({ open }) // 提供 open 方法，用于打开弹窗

/** 提交表单 */
const emit = defineEmits(['success']) // 定义 success 事件，用于操作成功后的回调
const submitForm = async () => {
  // 校验表单
  await formRef.value.validate()
  // 校验子表单（根据调查类型）
  const st = (formData.value as any).observationMethod
  if (st === '鸟体测量') {
    try {
      await measurementFormRef.value.validate()
    } catch (e) {
      subTabsName.value = 'measurement'
      return
    }
  }
  if (['样点观测','样线观测','分区观测'].includes(st)) {
    try {
      await surveyDetailFormRef.value.validate()
    } catch (e) {
      subTabsName.value = 'surveyDetail'
      return
    }
  }
  if (st === '红外相机记录') {
    try {
      await cameraTrapRecordFormRef.value.validate()
    } catch (e) {
      subTabsName.value = 'cameraTrapRecord'
      return
    }
  }
  if (st === '声纹记录') {
    try {
      await voiceprintRecordFormRef.value.validate()
    } catch (e) {
      subTabsName.value = 'voiceprintRecord'
      return
    }
  }
  // 提交请求
  formLoading.value = true
  try {
    const data = formData.value as unknown as monitorVO
    // 拼接子表的数据（根据调查类型）
    ;(data as any).measurements = (st === '鸟体测量' && measurementFormRef.value) ? measurementFormRef.value.getData() : []
    ;(data as any).surveyDetails = (['样点观测','样线观测','分区观测'].includes(st) && surveyDetailFormRef.value) ? surveyDetailFormRef.value.getData() : []
    ;(data as any).cameraTrapRecords = (st === '红外相机记录' && cameraTrapRecordFormRef.value) ? cameraTrapRecordFormRef.value.getData() : []
    ;(data as any).voiceprintRecords = (st === '声纹记录' && voiceprintRecordFormRef.value) ? voiceprintRecordFormRef.value.getData() : []
    normalizeUploadFields(data)
    if (formType.value === 'create') {
      await monitorApi.createmonitor(data)
      message.success(t('common.createSuccess'))
    } else {
      await monitorApi.updatemonitor(data)
      message.success(t('common.updateSuccess'))
    }
    dialogVisible.value = false
    // 发送操作成功的事件
    emit('success')
  } finally {
    formLoading.value = false
  }
}

/** 重置表单 */
const resetForm = () => {
  formData.value = {
    id: undefined,
    eventDate: undefined,
    observer: undefined,
    locationName: undefined,
    longitude: undefined,
    latitude: undefined,
    altitude: undefined,
    weather: undefined,
    temperature: undefined,
    observationGoal: undefined,
    observationMethod: undefined,
    reportId: undefined,
    notes: undefined,
    attachmentUrls: ''
  }
  formRef.value?.resetFields()
}
</script>

<style lang="scss" scoped>
.survey-form {
  .section-card {
    margin-bottom: 20px;
    border: 1px solid #e2e8f0;
    border-radius: 12px;
    overflow: hidden;
    background: #ffffff;
    box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05), 0 2px 4px -1px rgba(0, 0, 0, 0.02);
    transition: all 0.3s ease;

    &:hover {
      box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.05), 0 4px 6px -2px rgba(0, 0, 0, 0.01);
      border-color: #cbd5e1;
    }

    .section-header {
      display: flex;
      align-items: center;
      padding: 14px 20px;
      background: linear-gradient(135deg, #f8fafc 0%, #f1f5f9 100%);
      border-bottom: 1px solid #e2e8f0;
      font-size: 15px;
      font-weight: 700;
      color: #1e293b;
      letter-spacing: 0.3px;

      .section-icon {
        margin-right: 8px;
        color: #4f46e5;
        font-size: 18px;
      }
    }

    .section-body {
      padding: 24px 20px 8px;
    }
  }
}

// 统一表单元素精致感
:deep(.el-form-item) {
  margin-bottom: 20px;
}

:deep(.el-form-item__label) {
  font-weight: 600;
  color: #475569;
}

:deep(.el-input__wrapper),
:deep(.el-textarea__inner),
:deep(.el-select .el-input__wrapper) {
  box-shadow: 0 1px 2px 0 rgba(0, 0, 0, 0.05);
  border-radius: 8px;
  border: 1px solid #cbd5e1;
  transition: all 0.25s ease;
  background-color: #ffffff;
  
  &:hover {
    border-color: #94a3b8;
  }
  
  &.is-active, &:focus-within, &:focus {
    border-color: #4f46e5 !important;
    box-shadow: 0 0 0 3px rgba(79, 70, 229, 0.12) !important;
  }
}

// 选项卡片定制
.sub-tabs-container {
  margin-top: 24px;
  background: #ffffff;
  border-radius: 12px;
  border: 1px solid #e2e8f0;
  padding: 20px;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05);
}

.premium-sub-tabs {
  :deep(.el-tabs__nav-wrap::after) {
    height: 1px;
    background-color: #e2e8f0;
  }

  :deep(.el-tabs__active-bar) {
    background: linear-gradient(90deg, #4f46e5 0%, #7c3aed 100%);
    height: 3px;
    border-radius: 3px;
  }

  :deep(.el-tabs__item) {
    font-size: 14px;
    font-weight: 600;
    color: #64748b;
    padding: 0 24px;
    height: 44px;
    line-height: 44px;
    transition: all 0.2s ease;
    
    &:hover:not(.is-disabled) {
      color: #0f172a;
    }
    
    &.is-active {
      color: #4f46e5;
    }

    &.is-disabled {
      color: #cbd5e1;
      opacity: 0.6;
    }
  }
}

.tab-label-custom {
  display: flex;
  align-items: center;
  gap: 6px;
  
  .tab-icon-small {
    font-size: 15px;
  }
}

// 弹窗确认与取消按钮
.premium-dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 10px;
  
  .premium-confirm-btn {
    border-radius: 8px;
    padding: 8px 24px;
    font-weight: 600;
    background: linear-gradient(135deg, #4f46e5 0%, #7c3aed 100%);
    border: none;
    box-shadow: 0 4px 10px rgba(124, 58, 237, 0.25);
    transition: all 0.2s ease;
    
    &:hover {
      transform: translateY(-1px);
      box-shadow: 0 6px 14px rgba(124, 58, 237, 0.35);
    }
  }
  
  .premium-cancel-btn {
    border-radius: 8px;
    padding: 8px 24px;
    font-weight: 600;
    border: 1px solid #e2e8f0;
    background-color: #ffffff;
    color: #475569;
    transition: all 0.2s ease;
    
    &:hover {
      background-color: #f1f5f9;
      border-color: #cbd5e1;
    }
  }
}
</style>
