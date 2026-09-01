<script setup lang="ts" name="AnimalForm">
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Dialog } from '@/components/Dialog'
import { UploadImg } from '@/components/UploadFile'
import { createAnimal, getAnimal, updateAnimal } from '@/api/bio/species/animal'
import { getClassificationTree } from '@/api/bio/taxonomy/classification'
import { useUserStore } from '@/store/modules/user'
import type { AnimalVO } from '@/api/bio/species/animal'

const emit = defineEmits(['success'])
const formRef = ref()
const dialogVisible = ref(false)
const formLoading = ref(false)
const formType = ref('')
const animalId = ref(0)
const userStore = useUserStore()

// 分类树数据
const classificationTreeData = ref<any[]>([])

// 加载分类树数据
const loadClassificationTree = async () => {
  try {
    const response = await getClassificationTree()
    if (response && Array.isArray(response)) {
      classificationTreeData.value = response
      console.log('成功加载分类树数据:', response.length, '条记录')
    }
  } catch (error) {
    console.error('获取分类树数据失败:', error)
    ElMessage.error('获取分类树数据失败')
    classificationTreeData.value = []
  }
}

// 表单对象
type AnimalFormModel = AnimalVO & {
  recordTime?: string
  recordTimeStr?: string | null
}

const formData = reactive<AnimalFormModel>({
  animalId: undefined,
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
  appearanceImageUrl: '',
  habitatImageUrl: '',
  bodyImageUrl: '',
  headImageUrl: '',
  limpsImageUrl: '',
  tailImageUrl: '',
  videoUrls: '',
  notes: '',
  recordTime: undefined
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
    message: '请输入动物中文名称',
    trigger: 'blur'
  }],
  speciesNameLatin: [{
    required: true,
    message: '请输入动物拉丁名',
    trigger: 'blur'
  }]
})

// 标题计算属性
const dialogTitle = computed(() => {
  return formType.value === 'create' ? '添加动物信息' : '编辑动物信息'
})

// 表单重置
const resetForm = () => {
  formData.animalId = undefined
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
  formData.appearanceImageUrl = ''
  formData.habitatImageUrl = ''
  formData.bodyImageUrl = ''
  formData.headImageUrl = ''
  formData.limpsImageUrl = ''
  formData.tailImageUrl = ''
  formData.videoUrls = ''
  formData.notes = ''
  formData.recordTime = undefined
}

// 打开弹窗
const open = async (type: string, id?: number) => {
  dialogVisible.value = true
  formType.value = type
  resetForm()
  
  // 获取属列表
  await loadClassificationTree()
  
  if (type === 'create') {
    formData.creatorName = userStore.user?.nickname || ''
  } else if (type === 'update' && id) {
    animalId.value = id
    // 获取动物详情
    try {
      formLoading.value = true
      const res = await getAnimal(id)
      console.log('动物详情API响应:', res)
      
      // axios拦截器已经提取了data部分，直接使用res
      if (res) {
        // 先直接赋值基本数据
        Object.assign(formData, res)
        
        // 确保保护等级和濒危等级是字符串类型（el-select value需要字符串匹配）
        if (formData.protectionLevel !== null && formData.protectionLevel !== undefined) {
          formData.protectionLevel = String(formData.protectionLevel)
        }
        if (formData.endangeredLevel !== null && formData.endangeredLevel !== undefined) {
          formData.endangeredLevel = String(formData.endangeredLevel)
        }
        
        // 转换图片和视频字符串为数组格式，供UploadImgs组件使用
        const fileFields = [
          'appearanceImageUrl',
          'headImageUrl', 
          'bodyImageUrl',
          'habitatImageUrl',
          'limpsImageUrl',
          'tailImageUrl',
          'videoUrls'
        ]
        
        fileFields.forEach(field => {
          const value = formData[field]
          if (typeof value === 'string' && value.trim()) {
            // 有图片：字符串转为数组
            const urls = value.split(',').filter(url => url && url.trim())
            formData[field] = urls.length > 0 ? urls : null
          } else {
            // 无图片：设为null以显示正常的"+"号状态
            formData[field] = null
          }
        })
        
        console.log('动物详情加载成功:', formData.chineseName, formData.speciesNameLatin)
        console.log('图片数据转换后:', {
          外观图片: formData.appearanceImageUrl,
          头部图片: formData.headImageUrl,
          身体图片: formData.bodyImageUrl
        })
      } else {
        console.error('动物详情响应为空')
        ElMessage.error('获取动物详情失败：响应为空')
      }
    } catch (error) {
      ElMessage.error('获取动物详情失败')
    } finally {
      formLoading.value = false
    }
  }
}

// 提交表单
const submitForm = async () => {
  formLoading.value = true
  try {
    // 创建提交数据的副本，转换图片数组为逗号分隔的字符串
    const submitData: any = { ...formData }
    
    // 转换图片和视频字段：如果是数组，转换为逗号分隔的字符串
    const fileFields = [
      'appearanceImageUrl',
      'headImageUrl', 
      'bodyImageUrl',
      'habitatImageUrl',
      'limpsImageUrl',
      'tailImageUrl',
      'videoUrls'
    ]
    
    fileFields.forEach(field => {
      if (Array.isArray(submitData[field])) {
        console.log(`🔧 转换字段 ${field} 从数组:`, submitData[field])
        submitData[field] = submitData[field].join(',')
        console.log(`🔧 转换字段 ${field} 为字符串:`, submitData[field])
      }
    })
    
    console.log('📹 videoUrls最终值:', submitData.videoUrls)
    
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
    
    console.log('提交数据格式转换:', submitData)
    
    if (formType.value === 'create') {
      await createAnimal(submitData)
      ElMessage.success('新增成功')
    } else {
      await updateAnimal(submitData)
      ElMessage.success('修改成功')
    }
    dialogVisible.value = false
    emit('success')
  } catch (error: any) {
    console.error('提交错误:', error)
    ElMessage.error('操作失败')
  } finally {
    formLoading.value = false
  }
}



defineExpose({
  open
})
</script>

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
              />
            </el-form-item>
          </el-col>
          
          <el-col :span="12">
            <el-form-item label="种名称" prop="chineseName" required>
              <el-input v-model="formData.chineseName" placeholder="请输入动物种名称" />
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
              <el-input v-model="formData.alias" placeholder="请输入动物别名" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="保护级别" prop="protectionLevel">
              <el-select v-model="formData.protectionLevel" placeholder="国家保护级别" style="width: 100%">
                <el-option label="一级保护野生动物" value="0" />
                <el-option label="二级保护野生动物" value="1" />
                <el-option label="地方重点保护野生动物" value="2" />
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
      
      <!-- 详细特征 -->
      <div class="form-section">
        <h3 class="form-section-title">详细特征</h3>
        
        <el-form-item label="形态特征" prop="morphology">
          <el-input
            v-model="formData.morphology"
            type="textarea"
            :rows="4"
            placeholder="请输入形态特征"
          />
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
      </div>
      
      <!-- 图片信息 -->
      <div class="form-section">
        <h3 class="form-section-title">图片信息</h3>
        
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="外观图片">
              <div class="image-upload-container">
                <UploadImgs v-model="formData.appearanceImageUrl" :limit="5" :fileSize="100" accept=".png,.jpg,.jpeg" />
                <div class="upload-help">支持PNG、JPG格式，不超过100MB</div>
              </div>
            </el-form-item>
          </el-col>
          
          <el-col :span="8">
            <el-form-item label="头部图片">
              <div class="image-upload-container">
                <UploadImgs v-model="formData.headImageUrl" :limit="5" :fileSize="100" accept=".png,.jpg,.jpeg" />
                <div class="upload-help">支持PNG、JPG格式，不超过100MB</div>
              </div>
            </el-form-item>
          </el-col>
          
          <el-col :span="8">
            <el-form-item label="身体图片">
              <div class="image-upload-container">
                <UploadImgs v-model="formData.bodyImageUrl" :limit="5" :fileSize="100" accept=".png,.jpg,.jpeg" />
                <div class="upload-help">支持PNG、JPG格式，不超过100MB</div>
              </div>
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="栖息地图片">
              <div class="image-upload-container">
                <UploadImgs v-model="formData.habitatImageUrl" :limit="5" :fileSize="100" accept=".png,.jpg,.jpeg" />
                <div class="upload-help">支持PNG、JPG格式，不超过100MB</div>
              </div>
            </el-form-item>
          </el-col>
          
          <el-col :span="8">
            <el-form-item label="四肢图片">
              <div class="image-upload-container">
                <UploadImgs v-model="formData.limpsImageUrl" :limit="5" :fileSize="100" accept=".png,.jpg,.jpeg" />
                <div class="upload-help">支持PNG、JPG格式，不超过100MB</div>
              </div>
            </el-form-item>
          </el-col>
          
          <el-col :span="8">
            <el-form-item label="尾部图片">
              <div class="image-upload-container">
                <UploadImgs v-model="formData.tailImageUrl" :limit="5" :fileSize="100" accept=".png,.jpg,.jpeg" />
                <div class="upload-help">支持PNG、JPG格式，不超过100MB</div>
              </div>
            </el-form-item>
          </el-col>
        </el-row>
      </div>
      
      <!-- 视频信息 -->
      <div class="form-section">
        <h3 class="form-section-title">视频信息</h3>
        
        <el-row :gutter="16">
          <el-col :span="24">
            <el-form-item label="视频文件">
              <div class="video-upload-container">
                <UploadImgs 
                  v-model="formData.videoUrls" 
                  :fileType="['video/mp4', 'video/ogg', 'video/avi', 'video/quicktime', 'video/x-msvideo']" 
                  :fileSize="500" 
                  :limit="2"
                  accept=".mp4,.ogg,.avi,.rmvb,.mov"
                />
                <div class="upload-help">支持MP4、OGG、AVI、RMVB、MOV格式，最多2个，不超过500MB</div>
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
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" @click="submitForm" :loading="formLoading">确定</el-button>
    </template>
  </Dialog>
</template>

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

.video-upload-container {
  display: flex;
  flex-direction: column;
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
