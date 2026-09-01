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
              <el-form-item label="调查类型" prop="surveyType">
                <el-select v-model="formData.surveyType" placeholder="请选择调查类型" class="!w-full">
                  <el-option
                    v-for="dict in surveyTypeOptions"
                    :key="dict.value"
                    :label="dict.label"
                    :value="dict.value"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="活动编号" prop="surveyCode">
                <el-input v-model="formData.surveyCode" placeholder="请输入调查活动编号" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="样地名称" prop="siteName">
                <el-input v-model="formData.siteName" placeholder="请输入观测样地名称" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="样线/样方" prop="sampleCode">
                <el-input v-model="formData.sampleCode" placeholder="请输入样线/样方/陷阱编号" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="日期" prop="surveyDate">
                <el-date-picker v-model="formData.surveyDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" class="!w-full" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="开始时间" prop="startTime">
                <el-time-picker v-model="formData.startTime" value-format="HH:mm:ss" placeholder="选择时间" class="!w-full" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="结束时间" prop="endTime">
                <el-time-picker v-model="formData.endTime" value-format="HH:mm:ss" placeholder="选择时间" class="!w-full" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="观测人员" prop="observers">
                <el-input v-model="formData.observers" placeholder="请输入观测人员" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="记录人员" prop="recorder">
                <el-input v-model="formData.recorder" placeholder="请输入记录人员" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="海拔(m)" prop="altitudeM">
                <el-input v-model="formData.altitudeM" placeholder="请输入海拔" />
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
              <el-form-item label="起点纬度" prop="gpsStartLat">
                <el-input v-model="formData.gpsStartLat" placeholder="请输入起点/中心点纬度" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="起点经度" prop="gpsStartLon">
                <el-input v-model="formData.gpsStartLon" placeholder="请输入起点/中心点经度" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="终点纬度" prop="gpsEndLat">
                <el-input v-model="formData.gpsEndLat" placeholder="请输入终点纬度(样线法)" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="终点经度" prop="gpsEndLon">
                <el-input v-model="formData.gpsEndLon" placeholder="请输入终点经度(样线法)" />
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
            <el-col :span="8">
              <el-form-item label="天气状况" prop="weather">
                <el-input v-model="formData.weather" placeholder="请输入天气" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="气温(℃)" prop="airTempC">
                <el-input v-model="formData.airTempC" placeholder="请输入气温" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="湿度(%)" prop="humidityPercent">
                <el-input v-model="formData.humidityPercent" placeholder="请输入湿度" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="水温(℃)" prop="waterTempC">
                <el-input v-model="formData.waterTempC" placeholder="请输入水温" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="pH值" prop="waterPh">
                <el-input v-model="formData.waterPh" placeholder="请输入pH值" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="水深(cm)" prop="waterDepthCm">
                <el-input v-model="formData.waterDepthCm" placeholder="请输入水深" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="生境类型" prop="habitatType">
                <el-input v-model="formData.habitatType" placeholder="请输入生境类型" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="岸边植被" prop="shoreVegType">
                <el-input v-model="formData.shoreVegType" placeholder="请输入岸边植被类型" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="人为干扰" prop="disturbance">
                <el-input v-model="formData.disturbance" placeholder="请输入干扰类型" />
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
              <el-form-item label="备注" prop="remark">
                <el-input v-model="formData.remark" type="textarea" :rows="3" placeholder="请输入备注" />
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
        <el-tab-pane label="常规观测" name="obsGeneralA">
          <template #label>
            <span class="tab-label-custom">
              <Icon icon="ep:view" class="tab-icon-small" /> 常规观测
            </span>
          </template>
          <ObsGeneralAForm ref="obsGeneralAFormRef" :event-id="formData.id" />
        </el-tab-pane>
        <el-tab-pane label="标记重捕" name="obsMarkRecapB">
          <template #label>
            <span class="tab-label-custom">
              <Icon icon="ep:collection-tag" class="tab-icon-small" /> 标记重捕
            </span>
          </template>
          <ObsMarkRecapBForm ref="obsMarkRecapBFormRef" :event-id="formData.id" />
        </el-tab-pane>
        <el-tab-pane label="红外相机" name="cameraTrapC">
          <template #label>
            <span class="tab-label-custom">
              <Icon icon="ep:video-camera" class="tab-icon-small" /> 红外相机
            </span>
          </template>
          <CameraTrapCForm ref="cameraTrapCFormRef" :event-id="formData.id" />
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
import { SurveyEventApi, SurveyEventVO } from '@/api/animal/Amphib-monitor'
import { DICT_TYPE, getStrDictOptions } from '@/utils/dict'
import CameraTrapCForm from './components/CameraTrapCForm.vue'
import ObsGeneralAForm from './components/ObsGeneralAForm.vue'
import ObsMarkRecapBForm from './components/ObsMarkRecapBForm.vue'
import { UploadFile } from '@/components/UploadFile'

/** 两栖动物监测-调查活动主表（A/B/C公共信息） 表单 */
defineOptions({ name: 'SurveyEventForm' })

const { t } = useI18n() // 国际化
const message = useMessage() // 消息弹窗

const dialogVisible = ref(false) // 弹窗的是否展示
const dialogTitle = ref('') // 弹窗的标题
const formLoading = ref(false) // 表单的加载中：1）修改时的数据加载；2）提交的按钮禁用
const formType = ref('') // 表单的类型：create - 新增；update - 修改
const surveyTypeOptions = computed(() => {
  const dictOptions = getStrDictOptions(DICT_TYPE.AMPHIB_SURVEY_TYPE)
  if (dictOptions && dictOptions.length > 0) {
    return dictOptions
  }
  return [
    { label: '常规观测记录', value: 'A' },
    { label: '标记重捕记录', value: 'B' },
    { label: '红外相机记录', value: 'C' }
  ]
})
const formData = ref({
  id: undefined,
  surveyCode: undefined,
  surveyType: undefined,
  siteName: undefined,
  sampleCode: undefined,
  surveyDate: undefined,
  startTime: undefined,
  endTime: undefined,
  observers: undefined,
  recorder: undefined,
  gpsStartLat: undefined,
  gpsStartLon: undefined,
  gpsEndLat: undefined,
  gpsEndLon: undefined,
  altitudeM: undefined,
  weather: undefined,
  airTempC: undefined,
  humidityPercent: undefined,
  waterTempC: undefined,
  waterPh: undefined,
  waterDepthCm: undefined,
  habitatType: undefined,
  shoreVegType: undefined,
  disturbance: undefined,
  remark: undefined,
  attachmentUrls: ''
})
const formRules = reactive({
  surveyCode: [{ required: true, message: '调查活动编号不能为空', trigger: 'blur' }],
  surveyType: [{ required: true, message: '请选择调查类型', trigger: 'change' }],
  siteName: [{ required: true, message: '观测样地名称不能为空', trigger: 'blur' }],
  surveyDate: [{ required: true, message: '请选择调查日期', trigger: 'change' }]
})
const formRef = ref() // 表单 Ref

/** 子表的表单 */
const subTabsName = ref('obsGeneralA')
const cameraTrapCFormRef = ref()
const obsGeneralAFormRef = ref()
const obsMarkRecapBFormRef = ref()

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
      formData.value = await SurveyEventApi.getSurveyEvent(id)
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
  // 校验子表单
  try {
    await obsGeneralAFormRef.value.validate()
  } catch (e) {
    subTabsName.value = 'obsGeneralA'
    message.warning('请检查【常规观测】子表中的必填项')
    return
  }
  try {
    await obsMarkRecapBFormRef.value.validate()
  } catch (e) {
    subTabsName.value = 'obsMarkRecapB'
    message.warning('请检查【标记重捕】子表中的必填项')
    return
  }
  try {
    await cameraTrapCFormRef.value.validate()
  } catch (e) {
    subTabsName.value = 'cameraTrapC'
    message.warning('请检查【红外相机】子表中的必填项')
    return
  }
  // 提交请求
  formLoading.value = true
  try {
    const data = formData.value as unknown as SurveyEventVO
    // 确保 attachmentUrls 是逗号分隔的字符串
    if (Array.isArray((data as any).attachmentUrls)) {
      ;(data as any).attachmentUrls = ((data as any).attachmentUrls as string[]).join(',')
    }
    // 拼接子表的数据
    data.obsGeneralAs = obsGeneralAFormRef.value.getData()
    data.obsMarkRecapBs = obsMarkRecapBFormRef.value.getData()
    data.cameraTrapCs = cameraTrapCFormRef.value.getData()
    // 确保子表中 attachmentUrls 也是逗号分隔的字符串
    if (data.cameraTrapCs) {
      data.cameraTrapCs.forEach((item: any) => {
        if (Array.isArray(item.attachmentUrls)) {
          item.attachmentUrls = item.attachmentUrls.join(',')
        }
      })
    }
    if (formType.value === 'create') {
      await SurveyEventApi.createSurveyEvent(data)
      message.success(t('common.createSuccess'))
    } else {
      await SurveyEventApi.updateSurveyEvent(data)
      message.success(t('common.updateSuccess'))
    }
    dialogVisible.value = false
    // 发送操作成功的事件
    emit('success')
  } catch (error: any) {
    console.error('提交失败:', error)
    message.error(error?.message || '提交失败，请检查数据后重试')
  } finally {
    formLoading.value = false
  }
}

/** 重置表单 */
const resetForm = () => {
  formData.value = {
    id: undefined,
    surveyCode: undefined,
    surveyType: undefined,
    siteName: undefined,
    sampleCode: undefined,
    surveyDate: undefined,
    startTime: undefined,
    endTime: undefined,
    observers: undefined,
    recorder: undefined,
    gpsStartLat: undefined,
    gpsStartLon: undefined,
    gpsEndLat: undefined,
    gpsEndLon: undefined,
    altitudeM: undefined,
    weather: undefined,
    airTempC: undefined,
    humidityPercent: undefined,
    waterTempC: undefined,
    waterPh: undefined,
    waterDepthCm: undefined,
    habitatType: undefined,
    shoreVegType: undefined,
    disturbance: undefined,
    remark: undefined,
    attachmentUrls: ''
  }
  formRef.value?.resetFields()
}
</script>
<style lang="scss" scoped>
.survey-form {
  .section-card {
    margin-bottom: 20px; border: 1px solid #e2e8f0; border-radius: 12px;
    overflow: hidden; background: #ffffff;
    box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05), 0 2px 4px -1px rgba(0, 0, 0, 0.02);
    transition: all 0.3s ease;
    &:hover { box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.05), 0 4px 6px -2px rgba(0, 0, 0, 0.01); border-color: #cbd5e1; }
    .section-header {
      display: flex; align-items: center; padding: 14px 20px;
      background: linear-gradient(135deg, #f8fafc 0%, #f1f5f9 100%);
      border-bottom: 1px solid #e2e8f0; font-size: 15px;
      font-weight: 700; color: #1e293b; letter-spacing: 0.3px;
      .section-icon { margin-right: 8px; color: #4f46e5; font-size: 18px; }
    }
    .section-body { padding: 24px 20px 8px; }
  }
}
:deep(.el-form-item) { margin-bottom: 20px; }
:deep(.el-form-item__label) { font-weight: 600; color: #475569; }
:deep(.el-input__wrapper), :deep(.el-textarea__inner), :deep(.el-select .el-input__wrapper) {
  box-shadow: 0 1px 2px 0 rgba(0, 0, 0, 0.05); border-radius: 8px;
  border: 1px solid #cbd5e1; transition: all 0.25s ease; background-color: #ffffff;
  &:hover { border-color: #94a3b8; }
  &.is-active, &:focus-within, &:focus { border-color: #4f46e5 !important; box-shadow: 0 0 0 3px rgba(79, 70, 229, 0.12) !important; }
}
.sub-tabs-container {
  margin-top: 24px; background: #ffffff; border-radius: 12px;
  border: 1px solid #e2e8f0; padding: 20px;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05);
}
.premium-sub-tabs {
  :deep(.el-tabs__nav-wrap::after) { height: 1px; background-color: #e2e8f0; }
  :deep(.el-tabs__active-bar) { background: linear-gradient(90deg, #4f46e5 0%, #7c3aed 100%); height: 3px; border-radius: 3px; }
  :deep(.el-tabs__item) {
    font-size: 14px; font-weight: 600; color: #64748b; padding: 0 24px; height: 44px; line-height: 44px; transition: all 0.2s ease;
    &:hover:not(.is-disabled) { color: #0f172a; }
    &.is-active { color: #4f46e5; }
    &.is-disabled { color: #cbd5e1; opacity: 0.6; }
  }
}
.tab-label-custom { display: flex; align-items: center; gap: 6px; .tab-icon-small { font-size: 15px; } }
.premium-dialog-footer {
  display: flex; justify-content: flex-end; gap: 12px; margin-top: 10px;
  .premium-confirm-btn {
    border-radius: 8px; padding: 8px 24px; font-weight: 600;
    background: linear-gradient(135deg, #4f46e5 0%, #7c3aed 100%);
    border: none; box-shadow: 0 4px 10px rgba(124, 58, 237, 0.25); transition: all 0.2s ease;
    &:hover { transform: translateY(-1px); box-shadow: 0 6px 14px rgba(124, 58, 237, 0.35); }
  }
  .premium-cancel-btn {
    border-radius: 8px; padding: 8px 24px; font-weight: 600;
    border: 1px solid #e2e8f0; background-color: #ffffff; color: #475569; transition: all 0.2s ease;
    &:hover { background-color: #f1f5f9; border-color: #cbd5e1; }
  }
}
</style>