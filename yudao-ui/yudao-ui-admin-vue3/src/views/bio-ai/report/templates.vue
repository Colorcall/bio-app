<template>
  <div class="app-container">
    <el-card class="box-card">
      <template #header>
        <div class="card-header">
          <span>报告模板管理</span>
          <el-button type="primary" @click="handleCreate">创建模板</el-button>
        </div>
      </template>

      <div class="filter-container">
        <el-form :inline="true" :model="queryParams" class="demo-form-inline">
          <el-form-item label="模板名称">
            <el-input v-model="queryParams.name" placeholder="请输入模板名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="模板类型">
            <el-select v-model="queryParams.type" placeholder="请选择模板类型" clearable>
              <el-option label="生物多样性报告" value="biodiversity" />
              <el-option label="环境影响评估" value="environmental" />
              <el-option label="物种分析报告" value="species" />
              <el-option label="生态系统报告" value="ecosystem" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleQuery">查询</el-button>
            <el-button @click="resetQuery">重置</el-button>
          </el-form-item>
        </el-form>
      </div>

      <el-table v-loading="loading" :data="templateList" style="width: 100%">
        <el-table-column prop="name" label="模板名称" min-width="200" />
        <el-table-column prop="type" label="模板类型" width="120">
          <template #default="scope">
            <el-tag :type="getTypeTagType(scope.row.type)">
              {{ getTypeLabel(scope.row.type) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column prop="createdAt" label="创建时间" width="180" />
        <el-table-column prop="updatedAt" label="更新时间" width="180" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="scope">
            <el-button link type="primary" @click="handleView(scope.row)">查看</el-button>
            <el-button link type="primary" @click="handleEdit(scope.row)">编辑</el-button>
            <el-button link type="primary" @click="handleUse(scope.row)">使用</el-button>
            <el-button link type="danger" @click="handleDelete(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination
          v-model:current-page="queryParams.pageNo"
          v-model:page-size="queryParams.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          background
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleQuery"
          @current-change="handleQuery"
        />
      </div>
    </el-card>

    <!-- 创建/编辑模板对话框 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="800px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="模板名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入模板名称" />
        </el-form-item>
        <el-form-item label="模板类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择模板类型" style="width: 100%">
            <el-option label="生物多样性报告" value="biodiversity" />
            <el-option label="环境影响评估" value="environmental" />
            <el-option label="物种分析报告" value="species" />
            <el-option label="生态系统报告" value="ecosystem" />
          </el-select>
        </el-form-item>
        <el-form-item label="模板描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入模板描述" />
        </el-form-item>
        <el-form-item label="模板内容" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="10" placeholder="请输入模板内容（支持HTML格式）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitForm">确定</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'

defineOptions({ name: 'BioAiReportTemplates' })

// 类型定义
interface Template {
  id: number
  name: string
  type: string
  description: string
  content: string
  createdAt: string
  updatedAt: string
}

interface QueryParams {
  pageNo: number
  pageSize: number
  name: string
  type: string
}

interface TemplateForm {
  id?: number
  name: string
  type: string
  description: string
  content: string
}

// 响应式数据
const loading = ref(false)
const total = ref(0)
const templateList = ref<Template[]>([])
const dialogVisible = ref(false)
const dialogTitle = ref('')
const formRef = ref<FormInstance>()

// 查询参数
const queryParams = reactive<QueryParams>({
  pageNo: 1,
  pageSize: 20,
  name: '',
  type: ''
})

// 表单数据
const form = reactive<TemplateForm>({
  name: '',
  type: '',
  description: '',
  content: ''
})

// 表单验证规则
const rules: FormRules = {
  name: [
    { required: true, message: '请输入模板名称', trigger: 'blur' }
  ],
  type: [
    { required: true, message: '请选择模板类型', trigger: 'change' }
  ],
  content: [
    { required: true, message: '请输入模板内容', trigger: 'blur' }
  ]
}

// 获取类型标签样式
const getTypeTagType = (type: string): string => {
  const typeMap: Record<string, string> = {
    biodiversity: 'success',
    environmental: 'warning',
    species: 'info',
    ecosystem: 'primary'
  }
  return typeMap[type] || ''
}

// 获取类型标签文本
const getTypeLabel = (type: string): string => {
  const typeMap: Record<string, string> = {
    biodiversity: '生物多样性报告',
    environmental: '环境影响评估',
    species: '物种分析报告',
    ecosystem: '生态系统报告'
  }
  return typeMap[type] || type
}

// 查询模板列表
const getList = async () => {
  loading.value = true
  try {
    // TODO: 调用API获取模板列表
    // const res = await ReportTemplateApi.getTemplateList(queryParams)
    // templateList.value = res.data.list
    // total.value = res.data.total

    // 模拟数据
    templateList.value = [
      {
        id: 1,
        name: '标准生物多样性报告模板',
        type: 'biodiversity',
        description: '包含物种多样性、生态系统结构等标准指标的报告模板',
        content: '<h1>生物多样性报告</h1><p>这是一个标准模板...</p>',
        createdAt: '2024-01-01 10:00:00',
        updatedAt: '2024-01-01 10:00:00'
      },
      {
        id: 2,
        name: '环境影响评估模板',
        type: 'environmental',
        description: '用于评估项目对环境影响的报告模板',
        content: '<h1>环境影响评估报告</h1><p>这是一个环评模板...</p>',
        createdAt: '2024-01-02 10:00:00',
        updatedAt: '2024-01-02 10:00:00'
      }
    ]
    total.value = 2
  } catch (error) {
    console.error('获取模板列表失败:', error)
    ElMessage.error('获取模板列表失败')
  } finally {
    loading.value = false
  }
}

// 搜索
const handleQuery = () => {
  queryParams.pageNo = 1
  getList()
}

// 重置搜索
const resetQuery = () => {
  queryParams.name = ''
  queryParams.type = ''
  handleQuery()
}

// 创建模板
const handleCreate = () => {
  dialogTitle.value = '创建报告模板'
  dialogVisible.value = true
  resetForm()
}

// 查看模板
const handleView = (row: Template) => {
  // TODO: 实现查看模板详情
  ElMessage.info(`查看模板: ${row.name}`)
}

// 编辑模板
const handleEdit = (row: Template) => {
  dialogTitle.value = '编辑报告模板'
  dialogVisible.value = true
  Object.assign(form, row)
}

// 使用模板
const handleUse = (row: Template) => {
  // TODO: 使用模板创建报告
  ElMessage.success(`使用模板"${row.name}"创建报告`)
}

// 删除模板
const handleDelete = (row: Template) => {
  ElMessageBox.confirm(`确定要删除模板"${row.name}"吗？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      // TODO: 调用删除API
      // await ReportTemplateApi.deleteTemplate(row.id)
      ElMessage.success('删除成功')
      getList()
    } catch (error) {
      console.error('删除模板失败:', error)
      ElMessage.error('删除失败')
    }
  })
}

// 提交表单
const submitForm = async () => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (valid) {
      try {
        // TODO: 调用保存API
        if (form.id) {
          // await ReportTemplateApi.updateTemplate(form.id, form)
          ElMessage.success('更新成功')
        } else {
          // await ReportTemplateApi.createTemplate(form)
          ElMessage.success('创建成功')
        }
        dialogVisible.value = false
        getList()
      } catch (error) {
        console.error('保存模板失败:', error)
        ElMessage.error('保存失败')
      }
    }
  })
}

// 重置表单
const resetForm = () => {
  form.id = undefined
  form.name = ''
  form.type = ''
  form.description = ''
  form.content = ''
  formRef.value?.resetFields()
}

// 初始化
onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped>
.app-container {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.filter-container {
  margin-bottom: 20px;
}

.pagination-container {
  margin-top: 20px;
  text-align: right;
}

.dialog-footer {
  text-align: right;
}
</style>
