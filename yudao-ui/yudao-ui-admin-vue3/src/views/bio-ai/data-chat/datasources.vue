<template>
  <div class="datasources">
    <el-card>
      <template #header>
        <div class="header">
          <div class="header-left">
            <span class="title">数据源管理</span>
            <el-tag type="info" size="small">Text2SQL数据连接</el-tag>
          </div>
          <el-button v-if="isTenant1" type="primary" @click="showAddDialog = true">
            <el-icon><Plus /></el-icon>
            添加数据源
          </el-button>
        </div>
      </template>

      <!-- 空状态 -->
      <el-empty v-if="!loading && datasources.length === 0" :description="isTenant1 ? '暂无数据源' : '暂无数据源，请联系管理员添加'">
        <el-button v-if="isTenant1" type="primary" @click="showAddDialog = true">添加数据源</el-button>
      </el-empty>

      <el-table v-else :data="datasources" v-loading="loading">
        <el-table-column v-if="isTenant1" label="租户" width="120">
          <template #default="{ row }">
            <el-tag size="small">{{ row.tenantName || `租户${row.tenantId}` }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="数据源信息" min-width="200">
          <template #default="{ row }">
            <div class="ds-info">
              <el-icon class="ds-icon" :size="28" :color="getTypeColor(row.type)">
                <component :is="getTypeIcon(row.type)" />
              </el-icon>
              <div class="ds-detail">
                <div class="ds-name">{{ row.name }}</div>
                <div class="ds-meta">
                  <el-tag size="small" type="info">{{ row.type.toUpperCase() }}</el-tag>
                  <span class="ds-host">{{ row.host }}:{{ row.port }}</span>
                </div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="数据库" prop="database" width="150" />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'connected' ? 'success' : 'danger'" size="small">
              <el-icon v-if="row.status === 'connected'"><CircleCheck /></el-icon>
              <el-icon v-else><CircleClose /></el-icon>
              {{ row.status === 'connected' ? '已连接' : '断开' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="表数量" width="100" align="center">
          <template #default="{ row }">
            <el-tag type="info" size="small">{{ row.tableCount || 0 }} 表</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewSchema(row)">
              <el-icon><View /></el-icon>
              结构
            </el-button>
            <el-button link type="success" @click="testConnection(row.id)">
              <el-icon><Connection /></el-icon>
              测试
            </el-button>
            <el-button link type="danger" @click="deleteDatasource(row.id)">
              <el-icon><Delete /></el-icon>
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 添加数据源对话框 -->
    <el-dialog v-model="showAddDialog" title="添加数据源" width="500px">
      <el-form :model="formData" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="租户" prop="target_tenant_id">
          <el-select
            v-model="formData.target_tenant_id"
            placeholder="请选择目标租户"
            style="width: 100%"
            filterable
          >
            <el-option
              v-for="t in tenantList"
              :key="t.id"
              :label="t.name"
              :value="t.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="名称" prop="name">
          <el-input v-model="formData.name" placeholder="数据源名称" />
        </el-form-item>
        <el-form-item label="类型" prop="type">
          <el-select v-model="formData.type" style="width: 100%">
            <el-option label="MySQL" value="mysql" />
            <el-option label="PostgreSQL" value="postgresql" />
            <el-option label="SQLite" value="sqlite" />
          </el-select>
        </el-form-item>
        <el-form-item label="主机" prop="host">
          <el-input v-model="formData.host" placeholder="localhost" />
        </el-form-item>
        <el-form-item label="端口" prop="port">
          <el-input-number v-model="formData.port" :min="1" :max="65535" style="width: 100%" />
        </el-form-item>
        <el-form-item label="数据库" prop="database">
          <el-input v-model="formData.database" placeholder="数据库名" />
        </el-form-item>
        <el-form-item label="用户名" prop="username">
          <el-input v-model="formData.username" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="formData.password" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="testBeforeSave" :loading="testing">测试连接</el-button>
        <el-button @click="showAddDialog = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitting">保存</el-button>
      </template>
    </el-dialog>

    <!-- 表结构对话框 -->
    <el-dialog v-model="showSchemaDialog" :title="schemaDialogTitle" width="900px">
      <div v-loading="schemaLoading" style="min-height: 120px">
        <el-empty v-if="!schemaLoading && (!schemaData || !schemaData.tables || schemaData.tables.length === 0)" description="暂无表结构" />

        <el-collapse v-else>
          <el-collapse-item v-for="t in schemaData?.tables" :key="t.name" :name="t.name">
            <template #title>
              <div style="display: flex; align-items: center; gap: 8px">
                <span>{{ t.name }}</span>
                <el-tag v-if="t.comment" size="small" type="info">{{ t.comment }}</el-tag>
                <el-tag v-if="t.rowCount !== undefined && t.rowCount !== null" size="small" type="success">{{ t.rowCount }} 行</el-tag>
              </div>
            </template>

            <el-table :data="t.columns" size="small" border>
              <el-table-column prop="name" label="字段" width="180" />
              <el-table-column prop="type" label="类型" width="200" />
              <el-table-column label="约束" width="180">
                <template #default="{ row }">
                  <el-tag v-if="row.isPrimaryKey" size="small" type="warning" style="margin-right: 6px">PK</el-tag>
                  <el-tag v-if="row.isForeignKey" size="small" type="info">FK</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="可空" width="90" align="center">
                <template #default="{ row }">
                  <el-tag :type="row.nullable ? 'info' : 'danger'" size="small">{{ row.nullable ? '是' : '否' }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="comment" label="备注" min-width="200" />
            </el-table>

            <div v-if="t.sampleData && t.sampleData.length" style="margin-top: 12px">
              <div style="margin-bottom: 6px; font-weight: 500">样例数据</div>
              <pre style="background: var(--el-fill-color-light); padding: 10px; border-radius: 6px; overflow: auto; max-height: 180px">{{ JSON.stringify(t.sampleData[0], null, 2) }}</pre>
            </div>
          </el-collapse-item>
        </el-collapse>
      </div>
      <template #footer>
        <el-button @click="showSchemaDialog = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { Plus, View, Connection, Delete, CircleCheck, CircleClose, Coin, Grid } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import type { DatasourceVO, DatasourceCreateRequest, DatabaseSchema } from '@/api/bio-ai/types'
import { DatasourceApi } from '@/api/bio-ai'
import { getTenantId } from '@/utils/auth'
import * as TenantApi from '@/api/system/tenant'

defineOptions({ name: 'BioAiDataSources' })

const currentTenantId = computed(() => Number(getTenantId()) || 0)
const isTenant1 = computed(() => currentTenantId.value === 1)

interface TenantSimple {
  id: number
  name: string
}
const tenantList = ref<TenantSimple[]>([])

const loadTenantList = async () => {
  if (!isTenant1.value) return
  try {
    const res = await TenantApi.getTenantPage({ pageNo: 1, pageSize: 100 })
    if (res?.list) {
      tenantList.value = res.list.map((t: any) => ({ id: t.id, name: t.name }))
    }
  } catch (error) {
    console.error('加载租户列表失败:', error)
  }
}

const getTypeIcon = (type: string) => {
  const icons: Record<string, any> = {
    mysql: Coin,
    postgresql: Grid,
    sqlite: Coin
  }
  return icons[type] || Coin
}

const getTypeColor = (type: string) => {
  const colors: Record<string, string> = {
    mysql: 'var(--el-color-primary)',
    postgresql: 'var(--el-color-success)',
    sqlite: 'var(--el-color-info)'
  }
  return colors[type] || 'var(--el-color-primary)'
}

const loading = ref(false)
const submitting = ref(false)
const testing = ref(false)
const showAddDialog = ref(false)
const datasources = ref<DatasourceVO[]>([])
const formRef = ref<FormInstance>()

const showSchemaDialog = ref(false)
const schemaLoading = ref(false)
const schemaData = ref<DatabaseSchema | null>(null)
const schemaDialogTitle = ref('表结构')

const formData = reactive<DatasourceCreateRequest>({
  name: '',
  type: 'mysql',
  host: 'localhost',
  port: 3306,
  database: '',
  username: '',
  password: '',
  target_tenant_id: undefined
})

const rules: FormRules = {
  target_tenant_id: [{ required: true, message: '请选择目标租户', trigger: 'change' }],
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
  host: [{ required: true, message: '请输入主机', trigger: 'blur' }],
  port: [{ required: true, message: '请输入端口', trigger: 'blur' }],
  database: [{ required: true, message: '请输入数据库', trigger: 'blur' }],
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }]
}

const loadDatasources = async () => {
  loading.value = true
  try {
    const res = await DatasourceApi.getDatasourceList()
    if (res.code === 0) datasources.value = res.data
  } catch (error) {
    console.error('加载数据源失败:', error)
  } finally {
    loading.value = false
  }
}

const testConnection = async (id: string) => {
  try {
    await DatasourceApi.refreshDatasourceStatus(id)
    ElMessage.success('连接正常')
    loadDatasources()
  } catch (error) {
    ElMessage.error('连接失败')
  }
}

const testBeforeSave = async () => {
  testing.value = true
  try {
    const res = await DatasourceApi.testDatasourceConnection(formData)
    if (res.data.success) {
      ElMessage.success('连接成功')
    } else {
      ElMessage.error(res.data.message || '连接失败')
    }
  } catch (error) {
    ElMessage.error('连接失败')
  } finally {
    testing.value = false
  }
}

const viewSchema = async (ds: DatasourceVO) => {
  schemaDialogTitle.value = `查看 ${ds.name} 的表结构`
  showSchemaDialog.value = true
  schemaLoading.value = true
  schemaData.value = null
  try {
    const res = await DatasourceApi.getDatabaseSchema(ds.id)
    if (res.code === 0) {
      schemaData.value = res.data
    } else {
      ElMessage.error(res.msg || '获取表结构失败')
      showSchemaDialog.value = false
    }
  } catch (error) {
    ElMessage.error('获取表结构失败')
    showSchemaDialog.value = false
  } finally {
    schemaLoading.value = false
  }
}

const deleteDatasource = async (id: string) => {
  try {
    await ElMessageBox.confirm('确定删除该数据源吗？', '确认', { type: 'warning' })
    await DatasourceApi.deleteDatasource(id)
    ElMessage.success('删除成功')
    loadDatasources()
  } catch (error: any) {
    if (error !== 'cancel') ElMessage.error('删除失败')
  }
}

const resetForm = () => {
  formData.name = ''
  formData.type = 'mysql'
  formData.host = 'localhost'
  formData.port = 3306
  formData.database = ''
  formData.username = ''
  formData.password = ''
  formData.target_tenant_id = undefined
  formRef.value?.resetFields()
}

const submitForm = async () => {
  if (!formRef.value) return
  await formRef.value.validate()
  submitting.value = true
  try {
    const res = await DatasourceApi.createDatasource(formData)
    if (res.code !== undefined && res.code !== 0) {
      ElMessage.error(res.msg || '添加失败')
      return
    }
    ElMessage.success('添加成功')
    showAddDialog.value = false
    resetForm()
    await loadDatasources()
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.msg || error?.message || '添加失败')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadDatasources()
  loadTenantList()
})
</script>

<style lang="scss" scoped>
.datasources {
  padding: 16px;

  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .header-left {
      display: flex;
      align-items: center;
      gap: 12px;

      .title {
        font-weight: 500;
        font-size: 16px;
      }
    }
  }

  .ds-info {
    display: flex;
    align-items: center;
    gap: 12px;

    .ds-icon {
      flex-shrink: 0;
    }

    .ds-detail {
      .ds-name {
        font-weight: 500;
        margin-bottom: 4px;
      }

      .ds-meta {
        display: flex;
        align-items: center;
        gap: 8px;

        .ds-host {
          font-size: 12px;
          color: var(--el-text-color-secondary);
        }
      }
    }
  }
}
</style>
