<template>
  <Dialog :title="dialogTitle" v-model="dialogVisible" width="600px">
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="110px"
      v-loading="formLoading"
    >
      <el-form-item label="监测站名称" prop="stationName">
        <el-input v-model="formData.stationName" placeholder="请输入监测站名称" />
      </el-form-item>
      <el-form-item label="监测站级别" prop="stationLevel">
        <el-select v-model="formData.stationLevel" placeholder="请选择监测站级别" style="width:100%">
          <el-option label="国家级" value="国家级" />
          <el-option label="省级" value="省级" />
          <el-option label="市县级" value="市县级" />
          <el-option label="保护区级" value="保护区级" />
        </el-select>
      </el-form-item>
      <el-form-item label="负责人" prop="principal">
        <el-input v-model="formData.principal" placeholder="请输入负责人" />
      </el-form-item>
      <el-form-item label="联系电话" prop="contactPhone">
        <el-input v-model="formData.contactPhone" placeholder="请输入联系电话" />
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
import { EpidemicStationApi, EpidemicStationVO } from '@/api/animal/epidemicstation'
import { UploadFile as FileUpload } from '@/components/UploadFile'

/** 疫源疫病监测站 表单 */
defineOptions({ name: 'EpidemicStationForm' })

const { t } = useI18n() // 国际化
const message = useMessage() // 消息弹窗

const dialogVisible = ref(false) // 弹窗的是否展示
const dialogTitle = ref('') // 弹窗的标题
const formLoading = ref(false) // 表单的加载中：1）修改时的数据加载；2）提交的按钮禁用
const formType = ref('') // 表单的类型：create - 新增；update - 修改
const formData = ref({
  id: undefined,
  stationName: undefined,
  stationLevel: undefined,
  principal: undefined,
  contactPhone: undefined,
  notes: undefined,
  attachmentUrls: undefined,
})
const formRules = reactive({
  stationName: [{ required: true, message: '监测站名称不能为空', trigger: 'blur' }],
  stationLevel: [{ required: true, message: '监测站级别不能为空', trigger: 'change' }],
})
const formRef = ref() // 表单 ref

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
      formData.value = await EpidemicStationApi.getEpidemicStation(id)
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
    const data = formData.value as unknown as EpidemicStationVO
    if (formType.value === 'create') {
      await EpidemicStationApi.createEpidemicStation(data)
      message.success(t('common.createSuccess'))
    } else {
      await EpidemicStationApi.updateEpidemicStation(data)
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
    stationName: undefined,
    stationLevel: undefined,
    principal: undefined,
    contactPhone: undefined,
    notes: undefined,
  }
  formRef.value?.resetFields()
}
</script>