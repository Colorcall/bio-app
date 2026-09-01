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
        <el-form-item label="所种类别" prop="category">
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
          <el-button type="primary" @click="openForm('create')" v-hasPermi="['bio:species:create']">
            <Icon icon="ep:plus" class="mr-5px" /> 新增
          </el-button>
          <el-button type="success" @click="handleExport" :loading="exportLoading" v-hasPermi="['bio:species:export']">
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
        <el-table-column label="所属属" prop="genusName" min-width="120" />
        <el-table-column label="种名称" prop="name" min-width="120" />
        <el-table-column label="拉丁名" prop="latinName" min-width="150" />
        <el-table-column label="所属类别" prop="category" width="100" align="center">
          <template #default="scope">
            <el-tag :type="scope.row.category === '植物' ? 'success' : 'primary'">
              {{ scope.row.category }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="完整分类层级" prop="fullTaxonomy" min-width="200">
          <template #default="scope">
            <el-tooltip :content="scope.row.fullTaxonomy" placement="top">
              <span class="text-ellipsis">{{ scope.row.fullTaxonomy }}</span>
            </el-tooltip>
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
            <el-button link type="primary" @click="openForm('update', scope.row)" v-hasPermi="['bio:species:update']">
              编辑
            </el-button>
            <el-button link type="danger" @click="handleDelete(scope.row)" v-hasPermi="['bio:species:delete']">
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
        <el-form-item label="所属属" prop="genusId">
          <el-select v-model="formData.genusId" placeholder="请选择属数据" clearable>
            <el-option
              v-for="genusItem in genusOptions"
              :key="genusItem.id"
              :label="genusItem.name"
              :value="genusItem.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="种名称" prop="name">
          <el-input v-model="formData.name" placeholder="请输入种名称" />
        </el-form-item>
        <el-form-item label="拉丁名" prop="latinName">
          <el-input v-model="formData.latinName" placeholder="请输入拉丁名" />
        </el-form-item>
        <el-form-item label="种信息描述" prop="description">
          <el-input
            v-model="formData.description"
            type="textarea"
            :rows="3"
            placeholder="请输入种信息描述"
          />
        </el-form-item>
        
        <!-- 显示完整的分类层级信息（只读） -->
        <el-form-item label="完整分类层级" v-if="selectedGenusInfo">
          <el-input
            :value="getFullTaxonomyPath()"
            readonly
            placeholder="选择属后自动显示完整分类层级"
          />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="formLoading">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="SpeciesManagement">
import { ref, reactive, onMounted, computed, watch } from 'vue'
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
const genusOptions = ref([])
const selectedGenusInfo = ref(null)

const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  name: '',
  category: '',
  createTime: []
})

const formData = ref({
  id: undefined,
  genusId: '',
  name: '',
  latinName: '',
  description: ''
})

const formRules = {
  genusId: [{ required: true, message: '所属属不能为空', trigger: 'change' }],
  name: [{ required: true, message: '种名称不能为空', trigger: 'blur' }],
  latinName: [{ required: true, message: '拉丁名不能为空', trigger: 'blur' }]
}

/** 查询种信息列表 */
const getList = async () => {
  loading.value = true
  try {
    // 这里调用种信息管理的API
    console.log('查询种信息列表', queryParams)
    // 模拟数据
    setTimeout(() => {
      list.value = [
        {
          id: 1,
          genusName: '蔷薇属',
          name: '月季',
          latinName: 'Rosa chinensis',
          category: '植物',
          fullTaxonomy: '被子植物门 > 双子叶植物纲 > 蔷薇目 > 蔷薇科 > 蔷薇属 > 月季',
          creator: 'admin',
          createTime: new Date()
        },
        {
          id: 2,
          genusName: '豹属',
          name: '华南虎',
          latinName: 'Panthera tigris amoyensis',
          category: '动物',
          fullTaxonomy: '脊索动物门 > 哺乳纲 > 食肉目 > 猫科 > 豹属 > 华南虎',
          creator: 'admin',
          createTime: new Date()
        }
      ]
      total.value = 2
      loading.value = false
    }, 500)
  } catch (error) {
    console.error('获取种信息列表失败:', error)
    loading.value = false
  }
}

/** 获取属选项数据及其完整层级信息 */
const getGenusOptions = async () => {
  try {
    // 这里调用获取属信息列表的API，包含完整的层级信息
    console.log('获取属选项数据')
    // 模拟数据
    genusOptions.value = [
      { 
        id: 1, 
        name: '蔷薇属',
        fullPath: '被子植物门 > 双子叶植物纲 > 蔷薇目 > 蔷薇科 > 蔷薇属'
      },
      { 
        id: 2, 
        name: '豹属',
        fullPath: '脊索动物门 > 哺乳纲 > 食肉目 > 猫科 > 豹属'
      },
      { 
        id: 3, 
        name: '犬属',
        fullPath: '脊索动物门 > 哺乳纲 > 食肉目 > 犬科 > 犬属'
      }
    ]
  } catch (error) {
    console.error('获取属选项数据失败:', error)
  }
}

/** 监听属选择变化，更新完整分类层级信息 */
watch(() => formData.value.genusId, (newGenusId) => {
  if (newGenusId) {
    selectedGenusInfo.value = genusOptions.value.find(item => item.id === newGenusId)
  } else {
    selectedGenusInfo.value = null
  }
})

/** 获取完整分类层级路径 */
const getFullTaxonomyPath = () => {
  if (selectedGenusInfo.value && formData.value.name) {
    return `${selectedGenusInfo.value.fullPath} > ${formData.value.name}`
  } else if (selectedGenusInfo.value) {
    return `${selectedGenusInfo.value.fullPath} > [种名称]`
  }
  return ''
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
  getGenusOptions() // 获取属选项数据
  formVisible.value = true
  formTitle.value = type === 'create' ? '新增种信息' : '编辑种信息'
  
  if (type === 'create') {
    formData.value = {
      id: undefined,
      genusId: '',
      name: '',
      latinName: '',
      description: ''
    }
    selectedGenusInfo.value = null
  } else {
    formData.value = { ...row }
    // 设置选中的属信息
    selectedGenusInfo.value = genusOptions.value.find(item => item.id === row.genusId)
  }
}

/** 删除按钮操作 */
const handleDelete = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确定删除种信息"${row.name}"吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    // 这里调用删除API
    console.log('删除种信息:', row)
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
    console.log('导出种信息:', queryParams)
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
      console.log('更新种信息:', formData.value)
      ElMessage.success('更新成功')
    } else {
      // 新增
      console.log('新增种信息:', formData.value)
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

onMounted(() => {
  getList()
})
</script>

<style scoped>
.el-form-item {
  margin-bottom: 16px;
}

.text-ellipsis {
  display: inline-block;
  max-width: 180px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: middle;
}
</style>
