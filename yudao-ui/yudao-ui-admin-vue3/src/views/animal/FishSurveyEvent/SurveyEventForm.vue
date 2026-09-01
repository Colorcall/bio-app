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
                  <el-option label="渔获物与生物学测量" value="A" />
                  <el-option label="早期资源" value="B" />
                  <el-option label="声呐探测" value="C" />
                  <el-option label="标记重捕" value="D" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="活动编号" prop="surveyCode">
                <el-input v-model="formData.surveyCode" placeholder="请输入调查活动编号" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="水体名称" prop="waterBody">
                <el-input v-model="formData.waterBody" placeholder="请输入水体名称" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="断面/样点" prop="sectionName">
                <el-input v-model="formData.sectionName" placeholder="请输入断面/样点名称" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="日期" prop="surveyDate">
                <el-date-picker v-model="formData.surveyDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" class="!w-full" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="开始时间" prop="timeStart">
                <el-time-picker v-model="formData.timeStart" value-format="HH:mm:ss" placeholder="选择时间" class="!w-full" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="观测人员" prop="observers">
                <el-input v-model="formData.observers" placeholder="请输入观测人员" />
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
            <el-col :span="8">
              <el-form-item label="纬度" prop="gpsLat">
                <el-input v-model="formData.gpsLat" placeholder="请输入纬度" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="经度" prop="gpsLon">
                <el-input v-model="formData.gpsLon" placeholder="请输入经度" />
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

      <!-- ========== 环境参数 ========== -->
      <div class="section-card">
        <div class="section-header">
          <Icon icon="ep:cloudy" class="section-icon" /><span>环境参数</span>
        </div>
        <div class="section-body">
          <el-row :gutter="24">
            <el-col :span="8">
              <el-form-item label="天气" prop="weather">
                <el-input v-model="formData.weather" placeholder="请输入天气" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="水温(℃)" prop="waterTempC">
                <el-input v-model="formData.waterTempC" placeholder="请输入水温" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="pH值" prop="phValue">
                <el-input v-model="formData.phValue" placeholder="请输入pH值" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="溶氧(mg/L)" prop="doValue">
                <el-input v-model="formData.doValue" placeholder="请输入溶氧量" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="透明度(cm)" prop="transparencyCm">
                <el-input v-model="formData.transparencyCm" placeholder="请输入透明度" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="电导率" prop="conductivityUsCm">
                <el-input v-model="formData.conductivityUsCm" placeholder="µs/cm" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="底质类型" prop="substrateType">
                <el-select v-model="formData.substrateType" placeholder="请选择" class="!w-full">
                  <el-option label="请选择字典生成" value="" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="16">
              <el-form-item label="生境描述" prop="habitatDesc">
                <el-input v-model="formData.habitatDesc" placeholder="请输入生境/干扰描述" />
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
        <el-tab-pane label="渔获物与生物学测量" name="obsAdultCatchA">
          <template #label><span class="tab-label-custom"><Icon icon="ep:data-line" class="tab-icon-small" /> 渔获物测量</span></template>
          <ObsAdultCatchAForm ref="obsAdultCatchAFormRef" :event-id="formData.id" />
        </el-tab-pane>
        <el-tab-pane label="早期资源" name="obsEarlyResourceB">
          <template #label><span class="tab-label-custom"><Icon icon="ep:cherry" class="tab-icon-small" /> 早期资源</span></template>
          <ObsEarlyResourceBForm ref="obsEarlyResourceBFormRef" :event-id="formData.id" />
        </el-tab-pane>
        <el-tab-pane label="声呐探测" name="obsSonarC">
          <template #label><span class="tab-label-custom"><Icon icon="ep:mic" class="tab-icon-small" /> 声呐探测</span></template>
          <ObsSonarCForm ref="obsSonarCFormRef" :event-id="formData.id" />
        </el-tab-pane>
        <el-tab-pane label="标记重捕" name="obsMarkRecapD">
          <template #label><span class="tab-label-custom"><Icon icon="ep:collection-tag" class="tab-icon-small" /> 标记重捕</span></template>
          <ObsMarkRecapDForm ref="obsMarkRecapDFormRef" :event-id="formData.id" />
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
import { SurveyEventApi, SurveyEventVO } from '@/api/animal/Fishmonitor'
import ObsEarlyResourceBForm from './components/ObsEarlyResourceBForm.vue'
import ObsMarkRecapDForm from './components/ObsMarkRecapDForm.vue'
import ObsSonarCForm from './components/ObsSonarCForm.vue'
import ObsAdultCatchAForm from './components/ObsAdultCatchAForm.vue'
import { UploadFile } from '@/components/UploadFile'

/** 鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数） 表单 */
defineOptions({ name: 'SurveyEventForm' })

const { t } = useI18n() // 国际化
const message = useMessage() // 消息弹窗

const dialogVisible = ref(false) // 弹窗的是否展示
const dialogTitle = ref('') // 弹窗的标题
const formLoading = ref(false) // 表单的加载中：1）修改时的数据加载；2）提交的按钮禁用
const formType = ref('') // 表单的类型：create - 新增；update - 修改
const formData = ref({
  id: undefined,
  surveyCode: undefined,
  surveyType: undefined,
  waterBody: undefined,
  sectionName: undefined,
  surveyDate: undefined,
  timeStart: undefined,
  observers: undefined,
  gpsLat: undefined,
  gpsLon: undefined,
  altitudeM: undefined,
  weather: undefined,
  waterTempC: undefined,
  phValue: undefined,
  doValue: undefined,
  transparencyCm: undefined,
  conductivityUsCm: undefined,
  substrateType: undefined,
  habitatDesc: undefined,
  remark: undefined,
  attachmentUrls: ''
})
const formRules = reactive({
})
const formRef = ref() // 表单 Ref

/** 子表的表单 */
const subTabsName = ref('obsAdultCatchA')
const obsEarlyResourceBFormRef = ref()
const obsMarkRecapDFormRef = ref()
const obsSonarCFormRef = ref()
const obsAdultCatchAFormRef = ref()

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
    await obsAdultCatchAFormRef.value.validate()
  } catch (e) {
    subTabsName.value = 'obsAdultCatchA'
    return
  }
  try {
    await obsEarlyResourceBFormRef.value.validate()
  } catch (e) {
    subTabsName.value = 'obsEarlyResourceB'
    return
  }
  try {
    await obsSonarCFormRef.value.validate()
  } catch (e) {
    subTabsName.value = 'obsSonarC'
    return
  }
  try {
    await obsMarkRecapDFormRef.value.validate()
  } catch (e) {
    subTabsName.value = 'obsMarkRecapD'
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
    data.obsAdultCatchAs = obsAdultCatchAFormRef.value.getData()
    if (Array.isArray((data as any).obsAdultCatchAs)) {
      ;(data as any).obsAdultCatchAs = (data as any).obsAdultCatchAs.map((item) => ({
        ...item,
        photoFile: Array.isArray(item.photoFile) ? item.photoFile.join(',') : item.photoFile
      }))
    }
    data.obsEarlyResourceBs = obsEarlyResourceBFormRef.value.getData()
    data.obsSonarCs = obsSonarCFormRef.value.getData()
    data.obsMarkRecapDs = obsMarkRecapDFormRef.value.getData()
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
    waterBody: undefined,
    sectionName: undefined,
    surveyDate: undefined,
    timeStart: undefined,
    observers: undefined,
    gpsLat: undefined,
    gpsLon: undefined,
    altitudeM: undefined,
    weather: undefined,
    waterTempC: undefined,
    phValue: undefined,
    doValue: undefined,
    transparencyCm: undefined,
    conductivityUsCm: undefined,
    substrateType: undefined,
    habitatDesc: undefined,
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
    &:hover { box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.05); border-color: #cbd5e1; }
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
  border: 1px solid #e2e8f0; padding: 20px; box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05);
}
.premium-sub-tabs {
  :deep(.el-tabs__nav-wrap::after) { height: 1px; background-color: #e2e8f0; }
  :deep(.el-tabs__active-bar) { background: linear-gradient(90deg, #4f46e5 0%, #7c3aed 100%); height: 3px; border-radius: 3px; }
  :deep(.el-tabs__item) {
    font-size: 14px; font-weight: 600; color: #64748b; padding: 0 24px; height: 44px; line-height: 44px; transition: all 0.2s ease;
    &:hover:not(.is-disabled) { color: #0f172a; } &.is-active { color: #4f46e5; } &.is-disabled { color: #cbd5e1; opacity: 0.6; }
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