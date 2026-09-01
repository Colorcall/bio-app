<template>
  <div>
    <ContentWrap>
      <!-- 搜索工作区 -->
      <el-form
        ref="queryFormRef"
        :model="queryParams"
        :inline="true"
        label-width="100px"
      >
        <el-form-item label="搜索名称" prop="name">
          <el-input
            v-model="queryParams.name"
            placeholder="请输入关键词进行搜索"
            clearable
            @keyup.enter="handleQuery"
          />
        </el-form-item>
        <el-form-item label="所属类别" prop="category">
          <el-select v-model="queryParams.category" placeholder="筛选动物/植物类别" clearable>
            <el-option label="植物" value="植物" />
            <el-option label="动物" value="动物" />
          </el-select>
        </el-form-item>
        <el-form-item label="创建日期" prop="createTime">
          <el-date-picker
            v-model="queryParams.createTime"
            type="daterange"
            value-format="YYYY-MM-DD"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            :default-time="[new Date(2000, 1, 1, 0, 0, 0), new Date(2000, 1, 1, 23, 59, 59)]"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery">
            <Icon icon="ep:search" class="mr-5px" /> 查询
          </el-button>
          <el-button @click="resetQuery">
            <Icon icon="ep:refresh" class="mr-5px" /> 重置查询
          </el-button>
          <el-button type="primary" @click="openForm('create')" v-hasPermi="['bio:phylum:create']">
            <Icon icon="ep:plus" class="mr-5px" /> 新增
          </el-button>
          <el-button type="success" @click="handleExport" :loading="exportLoading" v-hasPermi="['bio:phylum:export']">
            <Icon icon="ep:download" class="mr-5px" /> 导出
          </el-button>
        </el-form-item>
      </el-form>
    </ContentWrap>

    <!-- 列表 -->
    <ContentWrap>
      <el-table
        v-loading="loading"
        :data="list"
        :stripe="true"
        :border="true"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" align="center" width="50" />
        <el-table-column label="序号" type="index" width="80" align="center" />
        <el-table-column label="门名称" prop="name" min-width="120" />
        <el-table-column label="拉丁名" prop="latinName" min-width="150" />
        <el-table-column label="所属类别" prop="category" width="100" align="center">
          <template #default="scope">
            <el-tag :type="scope.row.category === '植物' ? 'success' : 'primary'">
              {{ scope.row.category }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="国家保护级别" prop="protectionLevel" min-width="150" align="center">
          <template #default="scope">
            <el-tag
              v-if="scope.row.protectionLevel"
              :type="getProtectionLevelType(scope.row.protectionLevel)"
            >
              {{ scope.row.protectionLevel }}
            </el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="濒危等级(IUCN)" prop="iucnLevel" width="130" align="center">
          <template #default="scope">
            <el-tag
              v-if="scope.row.iucnLevel"
              :type="getIucnLevelType(scope.row.iucnLevel)"
            >
              {{ scope.row.iucnLevel }}
            </el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="创建人" prop="creator" width="100" />
        <el-table-column label="创建时间" align="center" width="160">
          <template #default="scope">
            {{ formatDate(scope.row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="180" fixed="right">
          <template #default="scope">
            <el-button link type="primary" @click="openForm('update', scope.row)" v-hasPermi="['bio:phylum:update']">
              编辑
            </el-button>
            <el-button link type="danger" @click="handleDelete(scope.row)" v-hasPermi="['bio:phylum:delete']">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <!-- 分页 -->
      <Pagination
        :total="total"
        v-model:page="queryParams.pageNo"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
      />
    </ContentWrap>

    <!-- 表单弹窗：添加/修改 -->
    <el-dialog
      :title="formTitle"
      v-model="formVisible"
      width="600px"
      append-to-body
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="120px"
        v-loading="formLoading"
      >
        <el-form-item label="所属类别" prop="category">
          <el-radio-group v-model="formData.category">
            <el-radio label="植物">植物</el-radio>
            <el-radio label="动物">动物</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="门名称" prop="name">
          <el-input v-model="formData.name" placeholder="请输入门名称" />
        </el-form-item>
        <el-form-item label="拉丁名" prop="latinName">
          <el-input v-model="formData.latinName" placeholder="请输入拉丁名" />
        </el-form-item>
        <el-form-item label="门信息描述" prop="description">
          <el-input
            v-model="formData.description"
            type="textarea"
            :rows="3"
            placeholder="请输入门信息描述"
          />
        </el-form-item>
        
        <!-- 植物保护级别 -->
        <el-form-item
          v-if="formData.category === '植物'"
          label="国家保护级别"
          prop="protectionLevel"
        >
          <el-select v-model="formData.protectionLevel" placeholder="请选择保护级别" clearable>
            <el-option label="国家一级保护野生植物" value="国家一级保护野生植物" />
            <el-option label="国家二级保护野生植物" value="国家二级保护野生植物" />
            <el-option label="非保护植物" value="非保护植物" />
          </el-select>
        </el-form-item>
        
        <!-- 动物保护级别 -->
        <el-form-item
          v-if="formData.category === '动物'"
          label="国家保护级别"
          prop="protectionLevel"
        >
          <el-select v-model="formData.protectionLevel" placeholder="请选择保护级别" clearable>
            <el-option label="国家重点保护野生动物" value="国家重点保护野生动物" />
            <el-option label="一级保护野生动物" value="一级保护野生动物" />
            <el-option label="二级保护野生动物" value="二级保护野生动物" />
            <el-option label="地方重点保护野生动物" value="地方重点保护野生动物" />
            <el-option label="三有保护动物" value="三有保护动物" />
            <el-option label="非保护动物" value="非保护动物" />
          </el-select>
        </el-form-item>
        
        <!-- 动物濒危等级 -->
        <el-form-item
          v-if="formData.category === '动物'"
          label="濒危等级(IUCN)"
          prop="iucnLevel"
        >
          <el-select v-model="formData.iucnLevel" placeholder="请选择濒危等级" clearable>
            <el-option label="无危(LC)" value="无危(LC)" />
            <el-option label="近危(NT)" value="近危(NT)" />
            <el-option label="易危(VU)" value="易危(VU)" />
            <el-option label="濒危(EN)" value="濒危(EN)" />
            <el-option label="极危(CR)" value="极危(CR)" />
            <el-option label="野外灭绝(EW)" value="野外灭绝(EW)" />
            <el-option label="灭绝(EX)" value="灭绝(EX)" />
          </el-select>
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="formLoading">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="PhylumManagement">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { formatDate } from '@/utils/formatTime'
import ContentWrap from '@/components/ContentWrap/src/ContentWrap.vue'
import Icon from '@/components/Icon/src/Icon.vue'
import Pagination from '@/components/Pagination/index.vue'

const loading = ref(true)
const list = ref([])
const total = ref(0)
const formRef = ref()
const exportLoading = ref(false)
const queryFormRef = ref()
const multipleSelection = ref([])
const formVisible = ref(false)
const formLoading = ref(false)
const formTitle = ref('')

const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  name: '',
  category: '',
  createTime: []
})

const formData = ref({
  id: undefined,
  name: '',
  latinName: '',
  category: '植物',
  description: '',
  protectionLevel: '',
  iucnLevel: ''
})

const formRules = {
  category: [{ required: true, message: '所属类别不能为空', trigger: 'change' }],
  name: [{ required: true, message: '门名称不能为空', trigger: 'blur' }],
  latinName: [{ required: true, message: '拉丁名不能为空', trigger: 'blur' }]
}

/** 查询门信息列表 */
const getList = async () => {
  loading.value = true
  try {
    // 这里调用门信息管理的API
    console.log('查询门信息列表', queryParams)
    // 模拟数据
    setTimeout(() => {
      list.value = [
        {
          id: 1,
          name: '被子植物门',
          latinName: 'Angiospermae',
          category: '植物',
          protectionLevel: '国家一级保护野生植物',
          iucnLevel: '',
          creator: 'admin',
          createTime: new Date()
        },
        {
          id: 2,
          name: '脊索动物门',
          latinName: 'Chordata',
          category: '动物',
          protectionLevel: '国家重点保护野生动物',
          iucnLevel: '濒危(EN)',
          creator: 'admin',
          createTime: new Date()
        }
      ]
      total.value = 2
      loading.value = false
    }, 500)
  } catch (error) {
    console.error('获取门信息列表失败:', error)
    loading.value = false
  }
}

/** 搜索按钮操作 */
const handleQuery = () => {
  queryParams.pageNo = 1
  getList()
}

/** 重置按钮操作 */
const resetQuery = () => {
  queryFormRef.value?.resetFields()
  handleQuery()
}

/** 多选框选中数据 */
const handleSelectionChange = (selection) => {
  multipleSelection.value = selection
}

/** 打开表单 */
const openForm = (type: string, row?: any) => {
  formVisible.value = true
  formTitle.value = type === 'create' ? '新增门信息' : '编辑门信息'
  
  if (type === 'create') {
    formData.value = {
      id: undefined,
      name: '',
      latinName: '',
      category: '植物',
      description: '',
      protectionLevel: '',
      iucnLevel: ''
    }
  } else {
    formData.value = { ...row }
  }
}

/** 删除按钮操作 */
const handleDelete = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确定删除门信息"${row.name}"吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    // 这里调用删除API
    console.log('删除门信息:', row)
    ElMessage.success('删除成功')
    getList()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败:', error)
    }
  }
}

/** 导出按钮操作 */
const handleExport = async () => {
  try {
    exportLoading.value = true
    // 这里调用导出API
    console.log('导出门信息:', queryParams)
    ElMessage.success('导出成功')
  } catch (error) {
    console.error('导出失败:', error)
  } finally {
    exportLoading.value = false
  }
}

/** 提交表单 */
const submitForm = async () => {
  const formEl = formRef.value
  if (!formEl) return
  
  const valid = await formEl.validate().catch(() => false)
  if (!valid) return
  
  try {
    formLoading.value = true
    
    if (formData.value.id) {
      // 更新
      console.log('更新门信息:', formData.value)
      ElMessage.success('更新成功')
    } else {
      // 新增
      console.log('新增门信息:', formData.value)
      ElMessage.success('新增成功')
    }
    
    formVisible.value = false
    getList()
  } catch (error) {
    console.error('保存失败:', error)
  } finally {
    formLoading.value = false
  }
}

/** 获取保护级别类型 */
const getProtectionLevelType = (level: string) => {
  if (level.includes('一级')) return 'danger'
  if (level.includes('二级')) return 'warning'
  if (level.includes('重点')) return 'danger'
  return 'info'
}

/** 获取濒危等级类型 */
const getIucnLevelType = (level: string) => {
  if (level.includes('灭绝')) return 'danger'
  if (level.includes('极危') || level.includes('濒危')) return 'danger'
  if (level.includes('易危')) return 'warning'
  if (level.includes('近危')) return 'warning'
  return 'success'
}

onMounted(() => {
  getList()
})
</script>

<style scoped>
.el-form-item {
  margin-bottom: 16px;
}
</style>
