<template>
  <div class="app-container">
    <doc-alert title="空间数据源管理" type="info" url="https://doc.iocoder.cn" />

    <!-- 搜索面板 -->
    <SearchPanel>
      <el-form ref="queryFormRef" :model="queryParams" :inline="true" label-width="85px">
        <el-form-item label="数据源名称" prop="name">
          <el-input
            v-model="queryParams.name"
            placeholder="请输入数据源名称"
            clearable
            @keyup.enter="handleQuery"
          />
        </el-form-item>
        <el-form-item label="数据源类型" prop="type">
          <el-select v-model="queryParams.type" placeholder="请选择数据源类型" clearable>
            <el-option label="PostGIS" value="postgis" />
            <el-option label="MySQL" value="mysql" />
            <el-option label="Oracle" value="oracle" />
            <el-option label="SQL Server" value="sqlserver" />
            <el-option label="GeoServer" value="geoserver" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="enabled">
          <el-select v-model="queryParams.enabled" placeholder="是否启用" clearable>
            <el-option label="启用" :value="true" />
            <el-option label="停用" :value="false" />
          </el-select>
        </el-form-item>
        <el-form-item label="创建时间" prop="createTime">
          <el-date-picker
            v-model="queryParams.createTime"
            value-format="YYYY-MM-DD HH:mm:ss"
            type="daterange"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            :default-time="[new Date('1 00:00:00'), new Date('1 23:59:59')]"
          />
        </el-form-item>
        <el-form-item>
          <el-button @click="handleQuery"><Icon icon="ep:search" /> 搜索</el-button>
          <el-button @click="resetQuery"><Icon icon="ep:refresh" /> 重置</el-button>
        </el-form-item>
      </el-form>
    </SearchPanel>

    <!-- 列表 -->
    <ContentWrap>
      <ListTableToolbar
        title="数据源列表"
        :total="total"
        v-model:density="tableDensity"
        v-model:columns="tableColumns"
        @refresh="getList"
      >
        <template #actions>
          <el-button
            type="primary"
            @click="openForm('create')"
            v-hasPermi="['webgis:datasource:create']"
          >
            <Icon icon="ep:plus" class="mr-5px" /> 新增
          </el-button>
          <el-button
            type="warning"
            plain
            @click="handleImport"
          >
            <Icon icon="ep:upload" class="mr-5px" /> 导入
          </el-button>
          <el-button
            type="success"
            plain
            @click="handleExport"
            :loading="exportLoading"
            v-hasPermi="['webgis:datasource:export']"
          >
            <Icon icon="ep:download" class="mr-5px" /> 导出
          </el-button>
        </template>
      </ListTableToolbar>
      <el-table v-loading="loading" :data="list" :size="tableDensity">
        <el-table-column label="编号" align="center" prop="id" width="80" v-if="tableColumns.id" />
        <el-table-column label="数据源名称" align="center" prop="name" min-width="120" v-if="tableColumns.name" />
        <el-table-column label="数据源类型" align="center" prop="type" width="100" v-if="tableColumns.type">
          <template #default="scope">
            <el-tag :type="getDatasourceTypeTagType(scope.row.type)">
              {{ getDatasourceTypeLabel(scope.row.type) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column
          label="连接URL"
          align="center"
          prop="url"
          min-width="250"
          :show-overflow-tooltip="true"
          v-if="tableColumns.url"
        />
        <el-table-column label="状态" align="center" prop="enabled" width="80" v-if="tableColumns.enabled">
          <template #default="scope">
            <el-tag :type="scope.row.enabled ? 'success' : 'danger'">
              {{ scope.row.enabled ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" align="center" prop="createTime" width="180" v-if="tableColumns.createTime">
          <template #default="scope">
            <span>{{ formatDate(scope.row.createTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="230" fixed="right">
          <template #default="scope">
            <el-button
              link
              type="primary"
              @click="openForm('update', scope.row.id)"
              v-hasPermi="['webgis:datasource:update']"
            >
              编辑
            </el-button>
            <el-button
              link
              type="success"
              @click="handleTestConnection(scope.row.id)"
              v-hasPermi="['webgis:datasource:query']"
            >
              测试连接
            </el-button>
            <el-button
              link
              type="danger"
              @click="handleDelete(scope.row)"
              v-hasPermi="['webgis:datasource:delete']"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <!-- 分页 -->
      <pagination
        v-if="total > 0"
        :total="total"
        v-model:page="queryParams.pageNo"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
      />
    </ContentWrap>

    <!-- 表单弹窗：添加/修改 -->
    <el-dialog
      :title="formTitle"
      v-model="dialogVisible"
      width="600px"
      append-to-body
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px">
        <el-form-item label="数据源名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入数据源名称" />
        </el-form-item>
        <el-form-item label="数据源类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择数据源类型" style="width: 100%">
            <el-option label="PostGIS" value="postgis" />
            <el-option label="MySQL" value="mysql" />
            <el-option label="Oracle" value="oracle" />
            <el-option label="SQL Server" value="sqlserver" />
            <el-option label="GeoServer" value="geoserver" />
          </el-select>
        </el-form-item>
        <el-form-item label="连接URL" prop="url">
          <el-input v-model="form.url" placeholder="请输入连接URL" />
          <div class="form-help-text">
            <template v-if="form.type === 'postgis'">
              格式: jdbc:postgresql://服务器地址:端口/数据库名
            </template>
            <template v-else-if="form.type === 'mysql'">
              格式: jdbc:mysql://服务器地址:端口/数据库名
            </template>
            <template v-else-if="form.type === 'oracle'">
              格式: jdbc:oracle:thin:@服务器地址:端口:SID
            </template>
            <template v-else-if="form.type === 'sqlserver'">
              格式: jdbc:sqlserver://服务器地址:端口;databaseName=数据库名
            </template>
            <template v-else-if="form.type === 'geoserver'">
              格式: http://服务器地址:端口/geoserver
            </template>
          </div>
        </el-form-item>
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            show-password
          />
        </el-form-item>
        <el-form-item label="测试查询" prop="testQuery" v-if="form.type !== 'geoserver'">
          <el-input v-model="form.testQuery" placeholder="请输入测试连接的查询语句" />
          <div class="form-help-text"> 留空则使用默认测试查询语句 </div>
        </el-form-item>
        <el-form-item label="高级配置" prop="config">
          <el-input
            v-model="form.config"
            type="textarea"
            placeholder="请输入JSON格式的数据源配置"
            :rows="6"
          />
        </el-form-item>
        <el-form-item label="状态" prop="enabled">
          <el-radio-group v-model="form.enabled">
            <el-radio :label="true">启用</el-radio>
            <el-radio :label="false">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="formLoading">确定</el-button>
      </template>
    </el-dialog>
    <!-- 导入弹窗 -->
    <DatasourceImportForm ref="importFormRef" @success="getList" />
  </div>
</template>

<script setup lang="ts">
import { formatDate } from '@/utils/formatTime'
import * as DatasourceApi from '@/api/webgis/datasource'
import download from '@/utils/download'
import DatasourceImportForm from './DatasourceImportForm.vue'
import { useMessage } from '@/hooks/web/useMessage'
import { FormInstance, FormRules } from 'element-plus'
import SearchPanel from '@/components/ListPage/SearchPanel.vue'
import ListTableToolbar from '@/components/ListPage/ListTableToolbar.vue'

const { t } = useI18n() // 国际化
const message = useMessage() // 消息弹窗

// 列表相关变量
const loading = ref(true)
const list = ref<DatasourceApi.DatasourceVO[]>([])
const total = ref(0)
const queryFormRef = ref<FormInstance>()
const queryParams = reactive<DatasourceApi.DatasourcePageReqVO>({
  pageNo: 1,
  pageSize: 10,
  name: undefined,
  type: undefined,
  enabled: undefined,
  createTime: []
})

// 表单相关变量
const dialogVisible = ref(false)
const formLoading = ref(false)
const formType = ref('')
const formRef = ref<FormInstance>()
const form = reactive<DatasourceApi.DatasourceCreateReqVO | DatasourceApi.DatasourceUpdateReqVO>({
  name: '',
  type: 'postgis',
  url: '',
  username: '',
  password: '',
  config: '',
  enabled: true,
  testQuery: ''
})
const formRules = reactive<FormRules>({
  name: [{ required: true, message: '数据源名称不能为空', trigger: 'blur' }],
  type: [{ required: true, message: '数据源类型不能为空', trigger: 'change' }],
  url: [{ required: true, message: '连接URL不能为空', trigger: 'blur' }]
})
const formTitle = computed(() => {
  return formType.value === 'create' ? '创建数据源' : '编辑数据源'
})

// 导出相关变量
const exportLoading = ref(false)

// 导入相关变量
const importFormRef = ref()

// 表格密度和列设置
const tableDensity = ref<'large' | 'default' | 'small'>('default')
const tableColumns = ref({
  id: true,
  name: true,
  type: true,
  url: true,
  enabled: true,
  createTime: true
})

// 初始化
onMounted(() => {
  getList()
})

// 获取列表数据
const getList = async () => {
  loading.value = true
  try {
    console.log('Fetching datasource list with params:', queryParams)
    const res = await DatasourceApi.getDatasourcePage(queryParams)
    console.log('Datasource list response:', res)

    // Handle different response structures
    if (res && res.data && res.data.list) {
      // Standard structure: { data: { list: [...], total: ... } }
      list.value = res.data.list
      total.value = res.data.total
      console.log(`Loaded ${res.data.list.length} datasources successfully`)
    } else if (res && Array.isArray(res.list)) {
      // Alternative structure: { list: [...], total: ... }
      list.value = res.list
      total.value = res.total || 0
      console.log(`Loaded ${res.list.length} datasources successfully (alternative format)`)
    } else if (res && Array.isArray(res)) {
      // Third possible structure: direct array
      list.value = res
      total.value = res.length
      console.log(`Loaded ${res.length} datasources successfully (array format)`)
    } else {
      // Fallback to empty list if the structure is not as expected
      list.value = []
      total.value = 0
      console.warn('Datasource list response structure unexpected:', res)
    }
  } catch (error) {
    console.error('Error fetching datasource list:', error)
    ElMessage.error('获取数据源列表失败')
  } finally {
    loading.value = false
  }
}

// 搜索操作
const handleQuery = () => {
  queryParams.pageNo = 1
  getList()
}

// 重置操作
const resetQuery = () => {
  queryFormRef.value?.resetFields()
  handleQuery()
}

// 打开表单
const openForm = (type: string, id?: number) => {
  formType.value = type
  dialogVisible.value = true
  resetForm()

  // 修改时，设置数据
  if (id) {
    getDatasource(id)
  }
}

// 获取数据源详情
const getDatasource = async (id: number) => {
  try {
    console.log('Fetching datasource details for ID:', id)
    const res = await DatasourceApi.getDatasource(id)
    console.log('Datasource detail response:', res)

    // Handle different response structures
    if (res && res.data) {
      // Standard structure: { data: {...} }
      Object.assign(form, res.data)
    } else if (res && res.id) {
      // Alternative structure: direct object
      Object.assign(form, res)
    } else {
      console.warn('Datasource detail response structure unexpected:', res)
      ElMessage.warning('数据源详情数据结构异常')
    }
  } catch (error) {
    console.error('Error fetching datasource details:', error)
    ElMessage.error('获取数据源详情失败')
  }
}

// 重置表单
const resetForm = () => {
  form.name = ''
  form.type = 'postgis'
  form.url = ''
  form.username = ''
  form.password = ''
  form.config = ''
  form.enabled = true
  form.testQuery = ''

  formRef.value?.resetFields()
}

// 提交表单
const submitForm = async () => {
  formRef.value?.validate(async (valid) => {
    if (!valid) return
    // 处理表单数据
    const data = { ...form }
    formLoading.value = true
    try {
      console.log('Submitting datasource form:', data)
      // 更新
      if (formType.value === 'update') {
        await DatasourceApi.updateDatasource(data)
        ElMessage.success('更新成功')
        console.log('Datasource updated successfully')
      } else {
        // 新增
        await DatasourceApi.createDatasource(data)
        ElMessage.success('创建成功')
        console.log('Datasource created successfully')
      }
      // 关闭弹窗
      dialogVisible.value = false

      // Always reset to page 1 when refreshing after create/update
      queryParams.pageNo = 1

      // Add a small delay before refreshing to ensure backend processing is complete
      console.log('Waiting 100ms before refreshing datasource list...')
      setTimeout(async () => {
        // 刷新列表数据
        await getList()
        console.log('Datasource list refreshed successfully')
      }, 100)
    } catch (error) {
      console.error('Error submitting datasource form:', error)
      ElMessage.error(formType.value === 'update' ? '更新失败' : '创建失败')
    } finally {
      formLoading.value = false
    }
  })
}

// 删除操作
const handleDelete = (row: DatasourceApi.DatasourceVO) => {
  ElMessageBox.confirm(`是否确认删除数据源"${row.name}"?`, '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  })
    .then(async () => {
      await DatasourceApi.deleteDatasource(row.id)
      ElMessage.success('删除成功')
      await getList()
    })
    .catch(() => {})
}

// 测试数据源连接
const handleTestConnection = async (id: number) => {
  try {
    loading.value = true
    await DatasourceApi.testConnection(id)
    ElMessage.success('连接成功')
  } catch (error) {
    console.error(error)
    ElMessage.error('连接失败，请检查连接信息')
  } finally {
    loading.value = false
  }
}

// 获取数据源类型标签类型
const getDatasourceTypeTagType = (type: string) => {
  switch (type) {
    case 'postgis':
      return 'primary'
    case 'mysql':
      return 'success'
    case 'oracle':
      return 'warning'
    case 'sqlserver':
      return 'danger'
    case 'geoserver':
      return 'info'
    default:
      return 'info'
  }
}

// 获取数据源类型标签文本
const getDatasourceTypeLabel = (type: string) => {
  switch (type) {
    case 'postgis':
      return 'PostGIS'
    case 'mysql':
      return 'MySQL'
    case 'oracle':
      return 'Oracle'
    case 'sqlserver':
      return 'SQL Server'
    case 'geoserver':
      return 'GeoServer'
    default:
      return type
  }
}

// 导出操作
const handleExport = async () => {
  try {
    // 导出的二次确认
    await message.exportConfirm()
    // 发起导出
    exportLoading.value = true
    const data = await DatasourceApi.exportDatasource(queryParams)
    download.excel(data, '数据源列表.xls')
  } catch {
  } finally {
    exportLoading.value = false
  }
}

// 导入操作
const handleImport = () => {
  importFormRef.value.open()
}
</script>

<style lang="scss" scoped>
.form-help-text {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.5;
  color: #909399;
}
</style>
