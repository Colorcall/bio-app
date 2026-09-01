<template>
  <Dialog :title="dialogTitle" v-model="dialogVisible" width="600px">
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="110px"
      v-loading="formLoading"
    >
      <el-form-item label="监测站" prop="stationId">
        <el-select v-model="formData.stationId" placeholder="请选择监测站" style="width:100%">
          <el-option
            v-for="s in stationList"
            :key="s.id"
            :label="s.stationName"
            :value="s.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="监测日期" prop="monitorDate">
        <el-date-picker
          v-model="formData.monitorDate"
          type="date"
          value-format="x"
          placeholder="选择日期"
          style="width:100%"
        />
      </el-form-item>
      <el-form-item label="物种名称" prop="speciesName">
        <el-input v-model="formData.speciesName" placeholder="请输入物种名称" />
      </el-form-item>
      <el-form-item label="种群数量" prop="populationCount">
        <el-input-number v-model="formData.populationCount" :min="0" style="width:100%" />
      </el-form-item>
      <el-form-item label="经度" prop="longitude">
        <el-input v-model="formData.longitude" placeholder="请输入经度" />
      </el-form-item>
      <el-form-item label="纬度" prop="latitude">
        <el-input v-model="formData.latitude" placeholder="请输入纬度" />
      </el-form-item>
      <el-form-item label="生态特征" prop="ecoFeatures">
        <el-input v-model="formData.ecoFeatures" type="textarea" placeholder="请输入生态特征" />
      </el-form-item>
      <el-form-item label="监测人" prop="monitorUser">
        <el-input v-model="formData.monitorUser" placeholder="请输入监测人" />
      </el-form-item>
      <el-form-item label="巡护路线" prop="patrolRoute">
        <el-input v-model="formData.patrolRoute" type="textarea" placeholder="请输入巡护路线（观测点）" />
      </el-form-item>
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
import { EpidemicRecordApi, EpidemicRecordVO } from '@/api/animal/epidemicrecord'
import { EpidemicStationApi, EpidemicStationVO } from '@/api/animal/epidemicstation'
import { UploadFile as FileUpload } from '@/components/UploadFile'

/** 疫源疫病监测记录 表单 */
defineOptions({ name: 'EpidemicRecordForm' })

const { t } = useI18n() // 国际化
const message = useMessage() // 消息弹窗

const dialogVisible = ref(false) // 弹窗的是否展示
const dialogTitle = ref('') // 弹窗的标题
const formLoading = ref(false) // 表单的加载中：1）修改时的数据加载；2）提交的按钮禁用
const formType = ref('') // 表单的类型：create - 新增；update - 修改
const formData = ref({
  id: undefined,
  stationId: undefined,
  monitorDate: undefined,
  speciesName: undefined,
  populationCount: undefined,
  longitude: undefined,
  latitude: undefined,
  ecoFeatures: undefined,
  monitorUser: undefined,
  patrolRoute: undefined,
  notes: undefined,
  attachmentUrls: undefined,
})
const formRules = reactive({
  stationId: [{ required: true, message: '监测站不能为空', trigger: 'change' }],
  monitorDate: [{ required: true, message: '监测日期不能为空', trigger: 'blur' }],
  speciesName: [{ required: true, message: '物种名称不能为空', trigger: 'blur' }],
})
const formRef = ref() // 表单 ref

const stationList = ref<EpidemicStationVO[]>([])

/** 打开弹窗 */
const open = async (type: string, id?: number) => {
  dialogVisible.value = true
  dialogTitle.value = t('action.' + type)
  formType.value = type
  resetForm()
  // 加载站列表
  stationList.value = await EpidemicStationApi.getEpidemicStationList()
  // 修改时，设置数据
  if (id) {
    formLoading.value = true
    try {
      formData.value = await EpidemicRecordApi.getEpidemicRecord(id)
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
  // 提交请求
  formLoading.value = true
  try {
    const data = formData.value as unknown as EpidemicRecordVO
    if (formType.value === 'create') {
      await EpidemicRecordApi.createEpidemicRecord(data)
      message.success(t('common.createSuccess'))
    } else {
      await EpidemicRecordApi.updateEpidemicRecord(data)
      message.success(t('common.updateSuccess'))
    }
    dialogVisible.value = false
    // 发送操作成功事件
    emit('success')
  } finally {
    formLoading.value = false
  }
}

/** 重置表单 */
const resetForm = () => {
  formData.value = {
    id: undefined,
    stationId: undefined,
    monitorDate: new Date().getTime(),
    speciesName: undefined,
    populationCount: undefined,
    longitude: undefined,
    latitude: undefined,
    ecoFeatures: undefined,
    monitorUser: undefined,
    patrolRoute: undefined,
    notes: undefined,
    attachmentUrls: undefined,
  }
  formRef.value?.resetFields()
}
</script>