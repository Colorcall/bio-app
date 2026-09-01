<template>
  <Dialog :title="dialogTitle" v-model="dialogVisible" width="980px" class="species-form-dialog">
    <el-form ref="formRef" :model="formData" :rules="formRules" label-width="96px" class="species-form">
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
                :props="{ children: 'children', label: 'name', value: 'id' }"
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
              <el-input v-model="formData.chineseName" placeholder="请输入真菌种名称" />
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
              <el-input v-model="formData.alias" placeholder="请输入别名" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="保护级别" prop="protectionLevel">
              <el-select v-model="formData.protectionLevel" placeholder="国家保护级别" style="width: 100%">
                <el-option label="国家一级保护" value="0" />
                <el-option label="国家二级保护" value="1" />
                <el-option label="地方重点保护/非保护" value="2" />
                <el-option label="三有保护" value="3" />
                <el-option label="非保护" value="4" />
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
          <el-input v-model="formData.habitat" type="textarea" :rows="4" placeholder="请输入生境特征" />
        </el-form-item>
        <el-form-item label="分布" prop="distributionDescription">
          <el-input v-model="formData.distributionDescription" type="textarea" :rows="4" placeholder="请输入分布" />
        </el-form-item>
        <el-form-item label="用途" prop="usageInfo">
          <el-input v-model="formData.usageInfo" type="textarea" :rows="4" placeholder="请输入用途" />
        </el-form-item>
      </div>

      <!-- 图片信息 -->
      <div class="form-section">
        <h3 class="form-section-title">图片信息</h3>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="菌根图片">
              <div class="image-upload-container">
                <UploadImgs v-model="formData.fungiImageUrl" :limit="9" :fileSize="100" accept=".png,.jpg,.jpeg" />
                <div class="upload-help">支持PNG、JPG格式，不超过100MB，最多9张</div>
              </div>
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <!-- 备注信息 -->
      <div class="form-section">
        <h3 class="form-section-title">备注信息</h3>
        <el-form-item label="备注信息" prop="notes">
          <el-input v-model="formData.notes" type="textarea" :rows="4" placeholder="请输入备注信息" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item label="是否显示" prop="displayed">
          <el-switch v-model="formData.displayed" active-text="显示" inactive-text="隐藏" />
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
      <el-button @click="handleCancel">取 消</el-button>
      <el-button type="primary" @click="submitForm" :loading="formLoading">确 定</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { createFungi, getFungi, updateFungi, type FungiVO } from '@/api/bio/species/fungi'
import { getClassificationTree } from '@/api/bio/taxonomy/classification'
import Dialog from '@/components/Dialog/src/Dialog.vue'
import UploadImgs from '@/components/UploadFile/src/UploadImgs.vue'

const emit = defineEmits(['success'])
const dialogVisible = ref(false)
const formLoading = ref(false)
const formType = ref('') // 'create' or 'update'
const fungiId = ref<number>()
const formRef = ref()

// 分类树数据
const classificationTreeData = ref<any[]>([])
const getClassificationTreeData = async () => {
  try {
    const response = await getClassificationTree()
    if (Array.isArray(response)) {
      classificationTreeData.value = response
    } else {
      classificationTreeData.value = []
      ElMessage.warning('分类数据为空或格式异常')
    }
  } catch (error: any) {
    classificationTreeData.value = []
    ElMessage.error('获取分类数据失败：' + (error.message || error))
  }
}

// 表单对象
type FungiFormModel = FungiVO & {
  recordTimeStr?: string | null
}

const formData = reactive<FungiFormModel>({
  fungiId: undefined,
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
  fungiImageUrl: '',
  notes: '',
  recordTime: undefined
})

// 校验规则
const formRules = reactive({
  genusId: [{ required: true, message: '请选择所属生物属', trigger: 'change' }],
  chineseName: [{ required: true, message: '请输入中文名称', trigger: 'blur' }],
  speciesNameLatin: [{ required: true, message: '请输入拉丁名', trigger: 'blur' }]
})

// 标题
const dialogTitle = computed(() => (formType.value === 'create' ? '添加真菌信息' : '编辑真菌信息'))

// 重置
const resetForm = () => {
  formData.fungiId = undefined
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
  formData.fungiImageUrl = ''
  formData.notes = ''
  formData.recordTime = undefined
  
  // 重置表单验证状态
  if (formRef.value) {
    formRef.value.clearValidate()
  }
}

// 打开
const open = async (type: string, id?: number) => {
  dialogVisible.value = true
  formType.value = type
  resetForm()
  await getClassificationTreeData()

  if (type === 'update' && id) {
    fungiId.value = id
    try {
      formLoading.value = true
      const res = await getFungi(id)
      if (res) {
        Object.assign(formData, res)
        
        // 确保保护等级和濒危等级是字符串类型（el-select value需要字符串匹配）
        if ((formData as any).protectionLevel !== null && (formData as any).protectionLevel !== undefined) {
          (formData as any).protectionLevel = String((formData as any).protectionLevel)
        }
        if ((formData as any).endangeredLevel !== null && (formData as any).endangeredLevel !== undefined) {
          (formData as any).endangeredLevel = String((formData as any).endangeredLevel)
        }
        
        // 将字符串图片字段转换为数组，便于 UploadImgs 预览
        const value = (formData as any).fungiImageUrl as any
        if (typeof value === 'string' && value.trim()) {
          const urls = value.split(',').filter((u: string) => u && u.trim())
          ;(formData as any).fungiImageUrl = urls.length > 0 ? urls : null
        } else if (!value) {
          ;(formData as any).fungiImageUrl = null
        }
      } else {
        ElMessage.error('获取真菌详情失败：响应为空')
      }
    } catch (error: any) {
      ElMessage.error('获取真菌详情失败：' + (error.message || error))
    } finally {
      formLoading.value = false
    }
  }
}

// 取消
const handleCancel = () => {
  resetForm()
  dialogVisible.value = false
}

// 提交
const submitForm = async () => {
  if (!formRef.value) {
    ElMessage.error('表单引用异常')
    return
  }
  try {
    const valid = await formRef.value.validate()
    if (!valid) {
      ElMessage.warning('请填写必填字段')
      return
    }
  } catch (error) {
    ElMessage.error('表单验证失败，请检查必填字段')
    return
  }

  formLoading.value = true
  try {
    // 将图片数组转换为逗号分隔字符串
    const submitData: any = { ...formData }
    const value = submitData.fungiImageUrl
    if (Array.isArray(value)) {
      submitData.fungiImageUrl = value.filter((u: string) => u && u.trim()).join(',')
    } else if (typeof value !== 'string') {
      submitData.fungiImageUrl = ''
    }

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
    if (formType.value === 'create') {
      await createFungi(submitData)
      ElMessage.success('新增成功')
    } else {
      await updateFungi(submitData)
      ElMessage.success('修改成功')
    }
    
    // 成功后重置表单
    resetForm()
    dialogVisible.value = false
    emit('success')
  } catch (error: any) {
    ElMessage.error('操作失败: ' + (error.response?.data?.msg || error.message || '未知错误'))
  } finally {
    formLoading.value = false
  }
}

defineExpose({ open })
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

.custom-tree-node {
  display: flex;
  align-items: center;
  width: 100%;
}

.node-label {
  color: var(--app-text);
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
