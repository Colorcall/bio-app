<template>
  <Dialog v-model="dialogVisible" :title="dialogTitle" width="980px" class="portal-form-dialog">
    <el-form
      ref="formRef"
      v-loading="formLoading"
      :model="formData"
      :rules="formRules"
      label-width="96px"
      class="portal-form"
    >
      <div class="form-section">
        <h3 class="form-section-title">基本信息</h3>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="新闻标题" prop="title">
              <el-input v-model="formData.title" placeholder="请输入新闻标题" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="作者" prop="author">
              <el-input v-model="formData.author" placeholder="请输入作者" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="分类" prop="category">
              <el-select v-model="formData.category" placeholder="请选择分类" class="w-full">
                <el-option label="保护动态" value="保护动态" />
                <el-option label="科研进展" value="科研进展" />
                <el-option label="政策法规" value="政策法规" />
                <el-option label="公告通知" value="公告通知" />
                <el-option label="活动资讯" value="活动资讯" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="标签" prop="tags">
              <el-input v-model="formData.tags" placeholder='请输入标签，JSON格式，如：["标签1","标签2"]' />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序号" prop="sort">
              <el-input-number
                v-model="formData.sort"
                :min="0"
                :max="999"
                controls-position="right"
                class="w-full"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="封面图片" prop="coverImage">
          <UploadImg v-model="formData.coverImage" :limit="1" />
        </el-form-item>
      </div>

      <div class="form-section">
        <h3 class="form-section-title">内容信息</h3>

        <el-form-item label="摘要" prop="summary">
          <el-input
            v-model="formData.summary"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="请输入新闻摘要，用于列表展示，不超过500字"
          />
        </el-form-item>

        <el-form-item label="正文内容" prop="content">
          <Editor v-model="formData.content" height="500px" />
        </el-form-item>
      </div>
    </el-form>

    <template #footer>
      <el-button :disabled="formLoading" type="primary" @click="submitForm">确 定</el-button>
      <el-button @click="dialogVisible = false">取 消</el-button>
    </template>
  </Dialog>
</template>

<script lang="ts" setup>
import { getNews, createNews, updateNews, type NewsVO } from '@/api/website/news'
import { Editor } from '@/components/Editor'
import { UploadImg } from '@/components/UploadFile'

defineOptions({ name: 'NewsForm' })

const { t } = useI18n() // 国际化
const message = useMessage() // 消息弹窗

const dialogVisible = ref(false) // 弹窗的是否展示
const dialogTitle = ref('') // 弹窗的标题
const formLoading = ref(false) // 表单的加载中：1）修改时的数据加载；2）提交的按钮禁用
const formType = ref('') // 表单的类型：create - 新增；update - 修改
const formData = ref({
  id: undefined,
  title: '',
  summary: '',
  content: '',
  coverImage: '',
  author: '',
  category: '',
  tags: '',
  sort: 0
})
const formRules = reactive({
  title: [{ required: true, message: '新闻标题不能为空', trigger: 'blur' }],
  summary: [
    { required: true, message: '新闻摘要不能为空', trigger: 'blur' },
    { max: 500, message: '摘要长度不能超过500个字符', trigger: 'blur' }
  ],
  content: [{ required: true, message: '新闻内容不能为空', trigger: 'blur' }]
})
const formRef = ref() // 表单 Ref

/** 打开弹窗 */
const open = async (type: string, id?: number) => {
  dialogVisible.value = true
  dialogTitle.value = type === 'create' ? '添加新闻' : '修改新闻'
  formType.value = type
  resetForm()
  // 修改时，设置数据
  if (id) {
    formLoading.value = true
    try {
      formData.value = await getNews(id)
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
    const data = formData.value as unknown as NewsVO
    if (formType.value === 'create') {
      await createNews(data)
      message.success(t('common.createSuccess'))
    } else {
      await updateNews(data)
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
    title: '',
    summary: '',
    content: '',
    coverImage: '',
    author: '',
    category: '',
    tags: '',
    sort: 0
  }
  formRef.value?.resetFields()
}
</script>

<style lang="scss" scoped>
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

.portal-form :deep(.el-form-item__label) {
  font-size: 12px;
  font-weight: 500;
  color: var(--app-text-secondary);
  white-space: nowrap;
}

.portal-form :deep(.el-input__wrapper),
.portal-form :deep(.el-textarea__inner),
.portal-form :deep(.el-select .el-input__wrapper) {
  border-radius: 6px;
}
</style>
