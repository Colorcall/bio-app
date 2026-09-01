<template>
  <Dialog :title="dialogTitle" v-model="dialogVisible" width="800px">
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="120px"
      v-loading="formLoading"
    >
      <el-tabs v-model="activeTab">
        <el-tab-pane label="基本信息" name="basic">
          <el-row>
            <el-col :span="12">
              <el-form-item label="植物" prop="plantId">
                <el-select
                  v-model="formData.plantId"
                  filterable
                  remote
                  reserve-keyword
                  placeholder="请输入植物名称搜索"
                  :remote-method="remoteSearchPlant"
                  :loading="plantSearchLoading"
                  clearable
                >
                  <el-option
                    v-for="plant in plantOptions"
                    :key="plant.id"
                    :label="`${plant.chineseName} (${plant.latinName})`"
                    :value="plant.id"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="监测人员" prop="monitorUserId">
                <el-select
                  v-model="formData.monitorUserId"
                  filterable
                  remote
                  reserve-keyword
                  placeholder="请输入用户名称搜索"
                  :remote-method="remoteSearchUser"
                  :loading="userSearchLoading"
                  clearable
                >
                  <el-option
                    v-for="user in userOptions"
                    :key="user.id"
                    :label="user.nickname"
                    :value="user.id"
                  />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <el-row>
            <el-col :span="12">
              <el-form-item label="监测点位" prop="siteId">
                <el-select
                  v-model="formData.siteId"
                  placeholder="请选择监测点位"
                  clearable
                  @change="handleSiteChange"
                >
                  <el-option
                    v-for="site in siteOptions"
                    :key="site.id"
                    :label="site.name"
                    :value="site.id"
                  />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="样方" prop="quadratId">
                <el-select
                  v-model="formData.quadratId"
                  placeholder="请选择样方"
                  clearable
                  :disabled="!formData.siteId"
                >
                  <el-option
                    v-for="quadrat in quadratOptions"
                    :key="quadrat.id"
                    :label="quadrat.name"
                    :value="quadrat.id"
                  />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <el-row>
            <el-col :span="12">
              <el-form-item label="监测时间" prop="monitorTime">
                <el-date-picker
                  v-model="formData.monitorTime"
                  type="datetime"
                  placeholder="请选择监测时间"
                  value-format="YYYY-MM-DD HH:mm:ss"
                  format="YYYY-MM-DD HH:mm:ss"
                />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="监测模板" prop="templateId">
                <el-select
                  v-model="formData.templateId"
                  placeholder="请选择监测模板"
                  clearable
                  @change="handleTemplateChange"
                >
                  <el-option
                    v-for="template in templateOptions"
                    :key="template.id"
                    :label="template.name"
                    :value="template.id"
                  />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <el-row>
            <el-col :span="12">
              <el-form-item label="覆盖度(%)" prop="coverage">
                <el-input-number
                  v-model="formData.coverage"
                  :min="0"
                  :max="100"
                  :precision="2"
                />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="平均高度(cm)" prop="height">
                <el-input-number
                  v-model="formData.height"
                  :min="0"
                  :precision="2"
                />
              </el-form-item>
            </el-col>
          </el-row>

          <el-row>
            <el-col :span="12">
              <el-form-item label="种群密度" prop="density">
                <el-input-number
                  v-model="formData.density"
                  :min="0"
                  :precision="2"
                />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="生长状态" prop="status">
                <el-select v-model="formData.status" placeholder="请选择生长状态" clearable>
                  <el-option label="良好" value="good" />
                  <el-option label="正常" value="normal" />
                  <el-option label="较差" value="poor" />
                  <el-option label="濒危" value="endangered" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="备注" prop="remark">
            <el-input
              v-model="formData.remark"
              type="textarea"
              placeholder="请输入备注"
            />
          </el-form-item>
        </el-tab-pane>

        <!-- 动态表单属性 -->
        <el-tab-pane label="监测数据" name="data">
          <div v-if="formData.monitorData && templateAttrs.length > 0">
            <el-row>
              <el-col :span="12" v-for="(field, index) in templateAttrs" :key="index">
                <el-form-item :label="field.fieldName">
                  <el-input 
                    v-if="field.fieldType === 'string'"
                    v-model="formData.monitorData[field.fieldCode]"
                    :placeholder="`请输入${field.fieldName}`"
                  />
                  <el-input-number 
                    v-else-if="field.fieldType === 'number'"
                    v-model="formData.monitorData[field.fieldCode]"
                    :placeholder="`请输入${field.fieldName}`"
                  />
                  <el-date-picker
                    v-else-if="field.fieldType === 'date'"
                    v-model="formData.monitorData[field.fieldCode]"
                    type="date"
                    :placeholder="`请选择${field.fieldName}`"
                  />
                  <el-select
                    v-else-if="field.fieldType === 'enum'"
                    v-model="formData.monitorData[field.fieldCode]"
                    :placeholder="`请选择${field.fieldName}`"
                  >
                    <el-option 
                      v-for="(option, optIndex) in field.options" 
                      :key="optIndex"
                      :label="option.label"
                      :value="option.value"
                    />
                  </el-select>
                  <span v-else>-</span>
                </el-form-item>
              </el-col>
            </el-row>
          </div>
          <el-empty v-else description="请先选择监测模板" />
        </el-tab-pane>

        <!-- 图片上传 -->
        <el-tab-pane label="监测图片" name="images">
          <el-upload
            :action="uploadUrl"
            :headers="uploadHeaders"
            list-type="picture-card"
            :on-preview="handlePictureCardPreview"
            :on-remove="handleRemove"
            :on-success="handleUploadSuccess"
            :before-upload="handleBeforeUpload"
            :file-list="fileList"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
          <el-dialog v-model="dialogImageVisible">
            <img w-full :src="dialogImageUrl" alt="监测图片" />
          </el-dialog>
        </el-tab-pane>
      </el-tabs>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取 消</el-button>
      <el-button type="primary" @click="submitForm" :disabled="formLoading">
        确 定
      </el-button>
    </template>
  </Dialog>
</template>

<script lang="ts" setup>
import { ref, computed } from 'vue'
import type { FormInstance, UploadFile, UploadUserFile } from 'element-plus'
import { getAccessToken } from '@/utils/auth'
import * as HerbMonitorApi from '@/api/plant/monitor/herb'
import * as SiteApi from '@/api/plant/site'
import * as QuadratApi from '@/api/plant/quadrat'
import * as PlantApi from '@/api/plant/bio/plant'
import * as UserApi from '@/api/system/user/index'
import * as TemplateApi from '@/api/plant/monitor/template'
import { Plus } from '@element-plus/icons-vue'
import type { MonitorRecordVO } from '@/api/plant/types'
import { useMessage } from '@/hooks/web/useMessage'

interface HerbMonitorFormData extends Partial<MonitorRecordVO> {
  monitorUserId?: number
  templateId?: number
  coverage?: number
  height?: number
  density?: number
  status?: number
  remark?: string
  imageIds?: number[]
  type?: number
  monitorData?: Record<string, any>
}

defineOptions({ name: 'HerbMonitorForm' })

const message = useMessage()
const dialogVisible = ref<boolean>(false)
const dialogTitle = ref<string>('') 
const formLoading = ref<boolean>(false) 
const formType = ref<string>('') 
const formRef = ref<FormInstance | null>(null)
const activeTab = ref<string>('basic')

const uploadUrl = computed(() => import.meta.env.VITE_BASE_URL + '/plant/monitor-image/upload')
const uploadHeaders = computed(() => {
  return {
    Authorization: 'Bearer ' + getAccessToken()
  }
})
const fileList = ref<UploadUserFile[]>([])
const dialogImageVisible = ref<boolean>(false)
const dialogImageUrl = ref<string>('')

const initMonitorData = () => {
  return {}
}

const formData = ref<HerbMonitorFormData>({
  id: undefined,
  plantId: undefined,
  siteId: undefined,
  quadratId: undefined,
  monitorUserId: undefined,
  monitorTime: undefined,
  templateId: undefined,
  coverage: undefined,
  height: undefined,
  density: undefined,
  status: undefined,
  remark: '',
  monitorData: initMonitorData(),
  imageIds: [],
  type: 3 
})

const formRules = ref({
  plantId: [
    { required: true, message: '请选择植物', trigger: 'change' }
  ],
  siteId: [
    { required: true, message: '请选择监测点位', trigger: 'change' }
  ],
  quadratId: [
    { required: true, message: '请选择样方', trigger: 'change' }
  ],
  monitorUserId: [
    { required: true, message: '请选择监测人员', trigger: 'change' }
  ],
  monitorTime: [
    { required: true, message: '请选择监测时间', trigger: 'change' }
  ],
  templateId: [
    { required: true, message: '请选择监测模板', trigger: 'change' }
  ],
  status: [
    { required: true, message: '请选择状态', trigger: 'change' }
  ],
  coverage: [
    { required: false, message: '请输入覆盖度', trigger: 'blur' }
  ],
  height: [
    { required: false, message: '请输入高度', trigger: 'blur' }
  ],
  density: [
    { required: false, message: '请输入密度', trigger: 'blur' }
  ]
})

const siteOptions = ref<any[]>([])
const quadratOptions = ref<any[]>([])
const plantOptions = ref<any[]>([])
const plantSearchLoading = ref<boolean>(false)
const userOptions = ref<UserApi.UserVO[]>([])
const userSearchLoading = ref(false)
const templateOptions = ref<any[]>([])
const templateAttrs = ref<any[]>([])

const normalizeToList = (val: any): any[] => {
  if (Array.isArray(val)) return val
  if (Array.isArray(val?.list)) return val.list
  if (Array.isArray(val?.data)) return val.data
  return []
}

const remoteSearchPlant = async (query: string) => {
  if (query !== '') {
    plantSearchLoading.value = true
    PlantApi.getPlantListByNameApi(query).then((response) => {
      plantOptions.value = normalizeToList(response)
    }).catch(() => {
      plantOptions.value = []
    }).finally(() => {
      plantSearchLoading.value = false
    })
  } else {
    plantOptions.value = []
  }
}

const remoteSearchUser = (query: string) => {
  if (query !== '') {
    userSearchLoading.value = true
    UserApi.getSimpleUserList().then((response) => {
      const filteredUsers = response.filter(user => 
        user.nickname?.toLowerCase().includes(query.toLowerCase()) ||
        user.username?.toLowerCase().includes(query.toLowerCase())
      )
      userOptions.value = filteredUsers
      userSearchLoading.value = false
    }).catch(() => {
      userSearchLoading.value = false
    })
  } else {
    userOptions.value = []
  }
}

const loadSiteOptions = () => {
  SiteApi.getSitePage({
    pageNo: 1,
    pageSize: 100
  }).then((response) => {
    siteOptions.value = (response as any)?.list || []
  })
}

const loadTemplateOptions = () => {
  TemplateApi.getMonitorTemplatePage({ type: 3, pageNo: 1, pageSize: 100 }).then((response) => {
    templateOptions.value = (response as any)?.list || []
  })
}

const handleSiteChange = async (siteId?: number) => {
  formData.value.quadratId = undefined
  quadratOptions.value = []
  if (!siteId) return
  try {
    const res = await QuadratApi.getQuadratPage({ siteId, pageNo: 1, pageSize: 100 })
    quadratOptions.value = (res as any)?.list || []
  } catch (error) {
    console.error('获取样方选项失败', error)
  }
}

const handleTemplateChange = (templateId?: number) => {
  templateAttrs.value = [] // 清空数组
  if (!formData.value.monitorData) {
    formData.value.monitorData = {}
  } else {
    formData.value.monitorData = {}
  }
  
  if (!templateId) return
  
  TemplateApi.getMonitorTemplate(templateId).then((template) => {
    if (template && template.fields) {
      templateAttrs.value.push(...template.fields)
      template.fields.forEach((field: any) => {
        if (field.defaultValue) {
          formData.value.monitorData![field.fieldCode] = field.defaultValue
        }
      })
    }
  }).catch(error => {
    console.error('获取模板详情失败', error)
  })
}

const handlePictureCardPreview = (file: UploadFile) => {
  if (file.url) {
    dialogImageUrl.value = file.url
    dialogImageVisible.value = true
  }
}

const handleRemove = (file: UploadFile) => {
  const imageId = (file as any).imageId
  if (imageId && formData.value.imageIds) {
    const index = formData.value.imageIds.indexOf(imageId)
    if (index !== -1) {
      formData.value.imageIds.splice(index, 1)
    }
  }
  return true
}

const handleUploadSuccess = (response: any, file: UploadUserFile) => {
  if (response && response.code === 0 && response.data) {
    const imageId = response.data
    if (!formData.value.imageIds) {
      formData.value.imageIds = []
    }
    formData.value.imageIds.push(imageId)
    
    if (file.uid) {
      const uploadedFile = fileList.value.find(item => item.uid === file.uid)
      if (uploadedFile) {
        (uploadedFile as any).imageId = imageId
      }
    }
  } else {
    message.error('上传失败: ' + (response?.msg || '未知错误'))
  }
}

// 文件上传前的校验
const handleBeforeUpload = (file: any) => {
  // 使用any类型访问图片类型和大小
  const isImage = file.type && typeof file.type === 'string' && file.type.startsWith('image/')
  const isLt5M = file.size && typeof file.size === 'number' && file.size / 1024 / 1024 < 5

  if (!isImage) {
    message.error('上传文件只能是图片格式!')
    return false
  }
  if (!isLt5M) {
    message.error('上传图片大小不能超过 5MB!')
    return false
  }
  return true
}

// 表单重置
const reset = () => {
  formData.value = {
    id: undefined,
    plantId: undefined,
    siteId: undefined,
    quadratId: undefined,
    monitorUserId: undefined,
    monitorTime: undefined,
    templateId: undefined,
    coverage: undefined,
    height: undefined,
    density: undefined,
    status: undefined,
    remark: '',
    monitorData: initMonitorData(),
    imageIds: [],
    type: 3 // Type 3 for herb monitoring
  }
  formRef.value?.clearValidate()
  plantOptions.value = []
  userOptions.value = []
  templateAttrs.value = []
  fileList.value = []
  dialogImageVisible.value = false
  dialogImageUrl.value = ''
  activeTab.value = 'basic'
}

// 提交表单
const submitForm = () => {
  if (!formRef.value) return
  
  formRef.value.validate((valid) => {
    if (!valid) return
    
    formLoading.value = true
    const data = { ...formData.value }
    
    // 判断是创建还是更新
    const requestApi = formType.value === 'create' 
      ? HerbMonitorApi.createHerbMonitorRecordApi
      : HerbMonitorApi.updateHerbMonitorRecordApi
    
    requestApi(data).then(() => {
      dialogVisible.value = false
      message.success(formType.value === 'create' ? '创建成功' : '更新成功')
      // 触发成功事件，用于刷新列表
      emit('success')
    }).finally(() => {
      formLoading.value = false
    })
  })
}

// 打开弹窗
const open = (type: string, id?: number) => {
  dialogVisible.value = true
  dialogTitle.value = type === 'create' ? '创建草本层监测记录' : '编辑草本层监测记录'
  formType.value = type
  reset() // 使用reset函数重置表单
  
  // 加载选项数据
  loadSiteOptions()
  loadTemplateOptions()
  
  // 如果是编辑操作，加载数据
  if (id) {
    formLoading.value = true
    HerbMonitorApi.getHerbMonitorRecordApi(id).then(async (res: any) => {
      formData.value = {
        ...(res || {}),
        monitorData: (res && res.monitorData) ? res.monitorData : {}
      }
      if (formData.value.templateId) {
        await handleTemplateChange(formData.value.templateId)
      }
      if (formData.value.siteId) {
        await handleSiteChange(formData.value.siteId)
      }
      
      // 设置默认激活的Tab
      activeTab.value = 'basic'
      
      // 加载图片
      if (formData.value.imageIds && formData.value.imageIds.length > 0) {
        fileList.value = formData.value.imageIds.map(imageId => ({
          name: `image-${imageId}`,
          url: `${import.meta.env.VITE_BASE_URL}/plant/monitor-image/get/${imageId}`,
          imageId // 添加自定义属性保存imageId
        }))
      }
      
      formLoading.value = false
    }).catch(() => {
      dialogVisible.value = false
      formLoading.value = false
    })
  }
}

const emit = defineEmits(['success'])
defineExpose({
  open
}) // 提供 open 方法
</script>
