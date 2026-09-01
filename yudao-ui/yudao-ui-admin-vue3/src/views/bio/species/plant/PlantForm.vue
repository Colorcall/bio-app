<template>
  <Dialog :title="dialogTitle" v-model="dialogVisible" width="980px" class="species-form-dialog">
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="96px"
      class="species-form"
    >
      <!-- 基本信息 -->
      <div class="form-section">
        <h3 class="form-section-title">基本信息</h3>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="门纲目科属" prop="genusId" required>
              <el-tree-select 
                v-model="formData.genusId" 
                :data="classificationTreeData"
                placeholder="选择门纲目科属"
                filterable
                check-strictly
                :render-after-expand="false"
                style="width: 100%"
                node-key="id"
                :props="{
                  children: 'children',
                  label: 'name',
                  value: 'id'
                }"
                :show-checkbox="false"
              >
                <template #default="{ data }">
                  <span class="custom-tree-node">
                    <span class="node-label">{{ data.name }}</span>
                    <span v-if="data.latinName" class="node-latin">({{ data.latinName }})</span>
                  </span>
                </template>
              </el-tree-select>
            </el-form-item>
          </el-col>
          
          <el-col :span="12">
            <el-form-item label="种名称" prop="chineseName" required>
              <el-input v-model="formData.chineseName" placeholder="请输入植物种名称" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="拉丁名" prop="speciesNameLatin" required>
              <el-input v-model="formData.speciesNameLatin" placeholder="请输入拉丁名" />
            </el-form-item>
          </el-col>
          
          <el-col :span="12">
            <el-form-item label="别名" prop="alias">
              <el-input v-model="formData.alias" placeholder="请输入植物别名" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="保护级别" prop="protectionLevel">
              <el-select v-model="formData.protectionLevel" placeholder="国家保护级别" style="width: 100%">
                <el-option label="国家一级保护野生植物" value="0" />
                <el-option label="国家二级保护野生植物" value="1" />
                <el-option label="地方重点保护/非保护植物" value="2" />
                <el-option label="三有保护动物" value="3" />
                <el-option label="非保护动物" value="4" />
              </el-select>
            </el-form-item>
          </el-col>
          
          <el-col :span="12">
            <el-form-item label="濒危等级" prop="endangeredLevel">
              <el-select v-model="formData.endangeredLevel" placeholder="濒危等级" style="width: 100%">
                <el-option label="灭绝 (EX)" value="0" />
                <el-option label="野生灭绝 (EW)" value="1" />
                <el-option label="极危 (CR)" value="2" />
                <el-option label="濒危 (EN)" value="3" />
                <el-option label="易危 (VU)" value="4" />
                <el-option label="近危 (NT)" value="5" />
                <el-option label="无危 (LC)" value="6" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
      </div>
      
      <!-- 详细描述信息 -->
      <div class="form-section">
        <h3 class="form-section-title">详细特征</h3>
        
        <el-form-item label="形态特征" prop="morphology">
          <el-input v-model="formData.morphology" type="textarea" :rows="4" placeholder="请输入形态特征" />
        </el-form-item>
        
        <el-form-item label="生境特征" prop="habitat">
          <el-input
            v-model="formData.habitat"
            type="textarea"
            :rows="4"
            placeholder="请输入生境特征"
          />
        </el-form-item>
        
        <el-form-item label="分布" prop="distributionDescription">
          <el-input
            v-model="formData.distributionDescription"
            type="textarea"
            :rows="4"
            placeholder="请输入分布"
          />
        </el-form-item>
        
        <el-form-item label="用途" prop="usageInfo">
          <el-input
            v-model="formData.usageInfo"
            type="textarea"
            :rows="4"
            placeholder="请输入用途"
          />
        </el-form-item>
      </div>
      
      <!-- 图片信息 -->
      <div class="form-section">
        <h3 class="form-section-title">图片信息</h3>
        
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="茎图片">
              <div class="image-upload-container">
                <UploadImgs v-model="formData.stemImageUrl" :limit="5" :fileSize="100" accept=".png,.jpg,.jpeg" />
                <div class="upload-help">支持PNG、JPG格式，不超过100MB</div>
              </div>
            </el-form-item>
          </el-col>
          
          <el-col :span="8">
            <el-form-item label="花图片">
              <div class="image-upload-container">
                <UploadImgs v-model="formData.flowerImageUrl" :limit="5" :fileSize="100" accept=".png,.jpg,.jpeg" />
                <div class="upload-help">支持PNG、JPG格式，不超过100MB</div>
              </div>
            </el-form-item>
          </el-col>

          <el-col :span="8">
            <el-form-item label="果图片">
              <div class="image-upload-container">
                <UploadImgs v-model="formData.fruitImageUrl" :limit="5" :fileSize="100" accept=".png,.jpg,.jpeg" />
                <div class="upload-help">支持PNG、JPG格式，不超过100MB</div>
              </div>
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="叶图片">
              <div class="image-upload-container">
                <UploadImgs v-model="formData.leafImageUrl" :limit="5" :fileSize="100" accept=".png,.jpg,.jpeg" />
                <div class="upload-help">支持PNG、JPG格式，不超过100MB</div>
              </div>
            </el-form-item>
          </el-col>
          
          <el-col :span="8">
            <el-form-item label="根图片">
              <div class="image-upload-container">
                <UploadImgs v-model="formData.rootImageUrl" :limit="5" :fileSize="100" accept=".png,.jpg,.jpeg" />
                <div class="upload-help">支持PNG、JPG格式，不超过100MB</div>
              </div>
            </el-form-item>
          </el-col>
          
          <el-col :span="8">
            <el-form-item label="全株图片">
              <div class="image-upload-container">
                <UploadImgs v-model="formData.wholeImageUrl" :limit="5" :fileSize="100" accept=".png,.jpg,.jpeg" />
                <div class="upload-help">支持PNG、JPG格式，不超过100MB</div>
              </div>
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="群落图片">
              <div class="image-upload-container">
                <UploadImgs v-model="formData.communityImageUrl" :limit="5" :fileSize="100" accept=".png,.jpg,.jpeg" />
                <div class="upload-help">支持PNG、JPG格式，不超过100MB</div>
              </div>
            </el-form-item>
          </el-col>
        </el-row>
      </div>
      
      <!-- 备注信息 -->
      <div class="form-section">
        <h3 class="form-section-title">备注信息</h3>
        
        <el-form-item label="备注信息" prop="remark">
          <el-input
            v-model="formData.remark"
            type="textarea"
            :rows="4"
            placeholder="请输入备注信息"
            maxlength="200"
            show-word-limit
          />
        </el-form-item>
        
        <el-form-item label="是否显示" prop="displayed">
          <el-switch
            v-model="formData.displayed"
            active-text="显示"
            inactive-text="隐藏"
          />
        </el-form-item>
        <el-form-item label="记录时间" prop="recordTime">
          <el-date-picker
            v-model="formData.recordTime"
            type="datetime"
            placeholder="选择记录时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
            clearable
          />
        </el-form-item>
      </div>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取 消</el-button>
      <el-button type="primary" @click="submitForm" :loading="formLoading">确 定</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { createPlant, getPlant, updatePlant } from '@/api/bio/species/plant'
import { getClassificationTree } from '@/api/bio/taxonomy/classification'
import { useUserStore } from '@/store/modules/user'
import { getAccessToken, getTenantId } from '@/utils/auth'
import UploadImgs from '@/components/UploadFile/src/UploadImgs.vue'
import Dialog from '@/components/Dialog/src/Dialog.vue'
import type { PlantVO } from '@/api/bio/species/plant'

const emit = defineEmits(['success'])
const dialogVisible = ref(false)
const formLoading = ref(false)
const formType = ref('') // 'create' or 'update'
const plantId = ref<number>()
const userStore = useUserStore()
const formRef = ref() // 表单引用

// 分类树数据
const classificationTreeData = ref<any[]>([])

// 获取分类树数据 - 获取所有分类数据
const getClassificationTreeData = async () => {
  try {
    console.log('开始获取分类数据...')
    
    const token = getAccessToken()
    const tenantId = getTenantId()
    
    console.log('认证信息:', { 
      hasToken: !!token, 
      tenantId: tenantId,
      tokenPrefix: token ? token.substring(0, 8) : 'none'
    })
    
    if (!token || !tenantId) {
      console.warn('Token 或 租户ID 缺失，无法获取分类数据')
      ElMessage.warning('用户未登录或租户信息缺失')
      return
    }

    // 获取所有分类数据（不过滤，获取完整的分类树）
    console.log('调用 getClassificationTree API...')
    const response = await getClassificationTree()
    
    console.log('分类数据API响应:', {
      hasResponse: !!response,
      responseType: typeof response,
      isArray: Array.isArray(response),
      dataLength: Array.isArray(response) ? response.length : 'N/A'
    })
    
    // 直接使用API返回的数据，它应该已经是树形结构了
    if (Array.isArray(response) && response.length > 0) {
      console.log('使用API返回的树形数据，数量:', response.length)
      console.log('第一个节点示例:', JSON.stringify(response[0], null, 2))
      
      classificationTreeData.value = response
      ElMessage.success(`成功加载 ${response.length} 个分类节点`)
    } else {
      console.warn('API返回数据格式异常:', response)
      ElMessage.warning('分类数据为空或格式异常')
      classificationTreeData.value = []
    }
  } catch (error: any) {
    console.error('获取分类数据详细错误:', error)
    console.error('错误响应:', error?.response)
    
    const errorMsg = error?.response?.data?.msg || error?.message || '未知错误'
    ElMessage.error('获取分类数据失败: ' + errorMsg)
    classificationTreeData.value = []
  }
}

// 表单对象
type PlantFormModel = PlantVO & {
  wholeImageUrl?: any
  recordTimeStr?: string | null
}

const formData = reactive<PlantFormModel>({
  plantId: undefined,
  genusId: null as any,
  speciesNameLatin: '',
  chineseName: '',
  alias: '',
  morphology: '',
  habitat: '',
  distributionDescription: '',
  usageInfo: '',
  protectionLevel: '',
  endangeredLevel: '',
  displayed: true,
  creatorName: '',
  remark: '',
  communityImageUrl: '',
  leafImageUrl: '',
  rootImageUrl: '',
  stemImageUrl: '',
  flowerImageUrl: '',
  fruitImageUrl: '',
  wholeImageUrl: ''
})

// 表单校验规则
const formRules = reactive({
  genusId: [{
    required: true,
    message: '请选择所属生物属',
    trigger: 'change'
  }],
  chineseName: [{
    required: true,
    message: '请输入植物中文名称',
    trigger: 'blur'
  }],
  speciesNameLatin: [{
    required: true,
    message: '请输入植物拉丁名',
    trigger: 'blur'
  }]
})

// 标题计算属性
const dialogTitle = computed(() => {
  return formType.value === 'create' ? '添加植物信息' : '编辑植物信息'
})

// 表单重置
const resetForm = () => {
  formData.plantId = undefined
  formData.genusId = null as any
  formData.speciesNameLatin = ''
  formData.chineseName = ''
  formData.alias = ''
  formData.morphology = ''
  formData.habitat = ''
  formData.distributionDescription = ''
  formData.usageInfo = ''
  formData.protectionLevel = ''
  formData.endangeredLevel = ''
  formData.displayed = true
  formData.creatorName = userStore.user?.nickname || ''
  formData.remark = ''
  formData.communityImageUrl = ''
  formData.leafImageUrl = ''
  formData.rootImageUrl = ''
  formData.stemImageUrl = ''
  formData.flowerImageUrl = ''
  formData.fruitImageUrl = ''
  formData.wholeImageUrl = ''
}

// 打开弹窗
const open = async (type: string, id?: number) => {
  dialogVisible.value = true
  formType.value = type
  resetForm()
  
  // 获取分类树数据
  await getClassificationTreeData()
  
  if (type === 'create') {
    formData.creatorName = userStore.user?.nickname || ''
  } else if (type === 'update' && id) {
    plantId.value = id
    // 获取植物详情
    try {
      formLoading.value = true
      console.log('开始获取植物详情, id:', id)
      const res = await getPlant(id)
      console.log('植物详情API响应:', res)
      
      // axios拦截器已经提取了data部分，直接使用res
      if (res) {
        Object.assign(formData, res)
        
        // 确保保护等级和濒危等级是字符串类型（el-select value需要字符串匹配）
        if (formData.protectionLevel !== null && formData.protectionLevel !== undefined) {
          formData.protectionLevel = String(formData.protectionLevel)
        }
        if (formData.endangeredLevel !== null && formData.endangeredLevel !== undefined) {
          formData.endangeredLevel = String(formData.endangeredLevel)
        }
        
        // 转换图片数据格式：逗号分隔字符串 -> 数组（适配UploadImgs组件）
        const imageFields = ['communityImageUrl', 'leafImageUrl', 'rootImageUrl', 'stemImageUrl', 'flowerImageUrl', 'fruitImageUrl', 'wholeImageUrl'] as const
        imageFields.forEach(field => {
          const value = (formData as any)[field]
          if (typeof value === 'string' && value.trim()) {
            // 有图片：字符串转为数组
            const urls = value.split(',').filter(url => url && url.trim())
            ;(formData as any)[field] = urls.length > 0 ? urls : null
          } else {
            // 无图片：设为null以显示正常的"+"号状态
            ;(formData as any)[field] = null
          }
        })
        
        console.log('植物详情加载成功:', formData.chineseName, formData.speciesNameLatin)
        console.log('图片数据转换后:', {
          茎图片: formData.stemImageUrl,
          花图片: formData.flowerImageUrl,
          叶图片: formData.leafImageUrl
        })
      } else {
        console.error('植物详情响应为空')
        ElMessage.error('获取植物详情失败：响应为空')
      }
    } catch (error: any) {
      console.error('获取植物详情失败:', error)
      ElMessage.error('获取植物详情失败：' + (error.message || error))
    } finally {
      formLoading.value = false
    }
  }
}

// 提交表单
const submitForm = async () => {
  console.log('开始提交植物表单...')
  
  // 先进行表单验证
  if (!formRef.value) {
    console.error('表单引用不存在')
    ElMessage.error('表单引用异常')
    return
  }
  
  try {
    const valid = await formRef.value.validate()
    if (!valid) {
      console.warn('表单验证失败')
      ElMessage.warning('请填写必填字段')
      return
    }
  } catch (error) {
    console.error('表单验证错误:', error)
    ElMessage.error('表单验证失败，请检查必填字段')
    return
  }
  
  // 检查认证信息
  const token = getAccessToken()
  const tenantId = getTenantId()
  
  console.log('提交前检查:', {
    hasToken: !!token,
    tenantId: tenantId,
    formType: formType.value,
    genusId: formData.genusId,
    chineseName: formData.chineseName,
    speciesNameLatin: formData.speciesNameLatin
  })
  
  if (!token || !tenantId) {
    console.error('认证信息缺失')
    ElMessage.error('用户未登录或租户信息缺失')
    return
  }
  
  // 验证必填字段
  if (!formData.genusId) {
    ElMessage.error('请选择所属生物属')
    return
  }
  
  if (!formData.chineseName?.trim()) {
    ElMessage.error('请输入植物中文名称')
    return
  }
  
  if (!formData.speciesNameLatin?.trim()) {
    ElMessage.error('请输入植物拉丁名')
    return
  }
  
  formLoading.value = true
  try {
    // 转换图片数据格式：数组 -> 逗号分隔字符串
    const submitData: any = { ...formData }
    const imageFields = ['communityImageUrl', 'leafImageUrl', 'rootImageUrl', 'stemImageUrl', 'flowerImageUrl', 'fruitImageUrl', 'wholeImageUrl'] as const
    
    imageFields.forEach(field => {
      const value = submitData[field]
      if (Array.isArray(value)) {
        // 数组转为逗号分隔字符串
        submitData[field] = value.filter((url: string) => url && url.trim()).join(',')
      } else if (typeof value === 'string') {
        // 保持字符串格式不变
        submitData[field] = value
      } else {
        // 其他情况设为空字符串
        submitData[field] = ''
      }
    })

    // 处理recordTime格式 - 发送本地时间字符串，避免时区转换问题
    if (submitData.recordTime && typeof submitData.recordTime === 'string' && submitData.recordTime.trim() !== '') {
      // 直接发送本地时间字符串，不进行UTC转换
      submitData.recordTimeStr = submitData.recordTime
    } else {
      // 如果为空或空字符串则设为null
      submitData.recordTimeStr = null
    }
    // 移除原来的recordTime字段，避免混淆
    delete submitData.recordTime
    
    console.log('提交表单数据:', JSON.stringify(submitData, null, 2))
    
    if (formType.value === 'create') {
      const result = await createPlant(submitData)
      console.log('创建植物成功:', result)
      ElMessage.success('新增成功')
    } else {
      const result = await updatePlant(submitData)
      console.log('更新植物成功:', result)
      ElMessage.success('修改成功')
    }
    
    dialogVisible.value = false
    emit('success')
  } catch (error: any) {
    console.error('提交表单详细错误:', error)
    console.error('错误响应:', error.response)
    console.error('表单数据:', formData)
    
    const errorMsg = error.response?.data?.msg || error.message || '未知错误'
    ElMessage.error('操作失败: ' + errorMsg)
    
    if (error.response?.status === 400) {
      ElMessage.warning('请求参数错误，请检查表单数据')
    } else if (error.response?.status === 403) {
      ElMessage.warning('权限不足，无法执行此操作')
    } else if (error.response?.status === 404) {
      ElMessage.warning('后端接口未找到，请检查服务端')
    } else if (error.response?.status === 500) {
      ElMessage.warning('服务器内部错误，请联系管理员')
    }
  } finally {
    formLoading.value = false
  }
}

// 移除图片
const removeImage = (field: keyof PlantFormModel) => {
  ;(formData as any)[field] = ''
}

defineExpose({
  open
})
</script>

<style scoped>
.form-section {
  margin-bottom: 16px;
  border: 1px solid var(--app-border);
  border-radius: var(--app-radius-sm);
  padding: 12px 16px;
  background-color: var(--app-surface);
  box-shadow: var(--app-shadow-sm);
}

.form-section-title {
  font-size: 13px;
  font-weight: 600;
  margin: -12px -16px 12px;
  padding: 10px 12px;
  background: var(--el-fill-color-light);
  border-bottom: 1px solid var(--app-border);
  border-left: 3px solid var(--el-color-primary);
  color: var(--app-text);
}

.image-upload-container {
  display: flex;
  flex-direction: column;
}

.upload-help {
  margin-top: 5px;
  color: var(--app-text-muted);
  font-size: 12px;
}

.image-preview-container {
  margin-top: 10px;
  width: 100%;
  max-width: 200px;
  border: 1px solid var(--app-border);
  border-radius: 4px;
  padding: 10px;
  background-color: var(--app-surface);
}

.image-preview {
  width: 100%;
  height: 100px;
  border-radius: 4px;
  overflow: hidden;
}

.image-actions {
  margin-top: 8px;
  display: flex;
  justify-content: center;
}

/* 分类树选择器样式 */
.custom-tree-node {
  display: flex;
  align-items: center;
  width: 100%;
}

.node-label {
  color: var(--app-text);
  font-weight: normal;
}

.node-latin {
  color: var(--app-text-muted);
  font-size: 12px;
  margin-left: 8px;
  font-style: italic;
}

.species-form :deep(.el-form-item__label) {
  font-size: 12px;
  font-weight: 500;
  color: var(--app-text-secondary);
  white-space: nowrap;
}

.species-form :deep(.el-input__wrapper),
.species-form :deep(.el-textarea__inner),
.species-form :deep(.el-select .el-input__wrapper),
.species-form :deep(.el-tree-select .el-input__wrapper) {
  border-radius: 6px;
}
</style>
