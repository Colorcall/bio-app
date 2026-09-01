<template>
  <Dialog :title="dialogTitle" v-model="dialogVisible">
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="100px"
      size="small"
      v-loading="formLoading"
    >
      <el-form-item label="站点名称" prop="name">
        <el-input v-model="formData.name" placeholder="请输入站点名称" />
      </el-form-item>
      <el-form-item label="位置" prop="location">
        <el-input v-model="formData.location" placeholder="请输入位置" />
      </el-form-item>
      <el-form-item label="监测类型" prop="stationType">
        <el-select v-model="formData.stationType" placeholder="请选择监测类型">
          <el-option label="水质监测" value="水质监测" />
          <el-option label="水文监测" value="水文监测" />
          <el-option label="气象监测" value="气象监测" />
        </el-select>
      </el-form-item>
      <el-form-item label="维修次数" prop="maintenanceFrequency">
        <el-input-number
          v-model="formData.maintenanceFrequency"
          :min="0"
          :step="1"
          controls-position="right"
        />
      </el-form-item>
      <el-form-item label="使用日期" prop="usageDate">
        <el-date-picker
          v-model="formData.usageDate"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="选择使用日期"
        />
      </el-form-item>
      <el-form-item label="附属物" prop="attachment">
        <el-input
          v-model="formData.attachment"
          type="textarea"
          placeholder="请输入附属物信息"
        />
      </el-form-item>
      <el-form-item label="经度" prop="longitude">
        <el-input-number
          v-model="formData.longitude"
          :precision="2"
          :step="0.01"
          :min="-180"
          :max="180"
          controls-position="right"
        />
      </el-form-item>
      <el-form-item label="纬度" prop="latitude">
        <el-input-number
          v-model="formData.latitude"
          :precision="2"
          :step="0.01"
          :min="-90"
          :max="90"
          controls-position="right"
        />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-radio-group v-model="formData.status">
          <el-radio :label="1">启用</el-radio>
          <el-radio :label="0">停用</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="备注" prop="remark">
        <el-input
          v-model="formData.remark"
          type="textarea"
          :autosize="{ minRows: 2, maxRows: 4 }"
          placeholder="请输入备注"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="submitForm" type="primary" :disabled="formLoading">确 定</el-button>
      <el-button @click="dialogVisible = false">取 消</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import { toRaw } from 'vue'
import * as EnvironmentalMonitoringStationApi from '@/api/env/station'
import type { EnvironmentalMonitoringStationVO } from '@/api/env/station'

const { t } = useI18n() // 国际化
const message = useMessage() // 消息弹窗

const dialogVisible = ref(false) // 弹窗的是否展示
const dialogTitle = ref('') // 弹窗的标题
const formLoading = ref(false) // 表单的加载中：1）修改时的数据加载；2）提交的按钮禁用
const formType = ref('') // 表单的类型：create - 新增；update - 修改
const formData = ref({
  id: undefined,
  name: '',
  stationType: '',
  location: '',
  maintenanceFrequency: 0,
  usageDate: '',
  attachment: '',
  longitude: 0,
  latitude: 0,
  status: 1,
  remark: ''
})
const formRules = reactive({
  name: [{ required: true, message: '站点名称不能为空', trigger: 'blur' }],
  stationType: [{ required: true, message: '监测类型不能为空', trigger: 'change' }],
  status: [{ required: true, message: '状态不能为空', trigger: 'change' }]
})
const formRef = ref() // 表单 Ref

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
      formData.value = await EnvironmentalMonitoringStationApi.getEnvironmentalMonitoringStation(id)
    } catch (error: any) {
      if (error.response?.status === 404) {
        message.warning('环境监测站点API暂不可用，使用模拟数据')
        // 使用模拟数据
        formData.value = {
          id: 1,
          name: '北京环境监测站1号',
          stationType: '空气质量监测',
          location: '北京市朝阳区',
          maintenanceFrequency: 2,
          usageDate: '2024-01-15',
          attachment: '温度传感器、湿度传感器',
          longitude: 116.4074,
          latitude: 39.9042,
          status: 1,
          remark: '主要监测PM2.5和PM10'
        }
      }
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
  if (!formRef) return
  const valid = await formRef.value.validate()
  if (!valid) return
  // 提交请求
  formLoading.value = true
  try {
    const raw = toRaw(formData.value)
    const data = { ...(raw as any), status: Number(raw.status) } as unknown as EnvironmentalMonitoringStationVO
    if (formType.value === 'create') {
      await EnvironmentalMonitoringStationApi.createEnvironmentalMonitoringStation(data)
      message.success(t('common.createSuccess'))
    } else {
      await EnvironmentalMonitoringStationApi.updateEnvironmentalMonitoringStation(data)
      message.success(t('common.updateSuccess'))
    }
    dialogVisible.value = false
    // 发送操作成功的事件
    emit('success')
  } catch (error: any) {
    if (error.response?.status === 404) {
      message.warning('环境监测站点API暂不可用，无法执行保存操作')
    }
  } finally {
    formLoading.value = false
  }
}

/** 重置表单 */
const resetForm = () => {
  formData.value = {
    id: undefined,
    name: '',
    stationType: '',
    location: '',
    maintenanceFrequency: 0,
    usageDate: '',
    attachment: '',
    longitude: 0,
    latitude: 0,
    status: 1,
    remark: ''
  }
  formRef.value?.resetFields()
}
</script>
