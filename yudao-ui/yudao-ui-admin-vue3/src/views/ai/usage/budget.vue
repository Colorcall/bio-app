<template>
  <div class="budget-management">
    <!-- 页面标题 -->
    <ContentWrap>
      <div class="header-section">
        <h2 class="page-title">
          <Icon icon="ep:setting" class="mr-8px" />
          租户预算配置
        </h2>
        <div class="header-actions">
          <el-button type="primary" @click="openDialog(null)">
            <Icon icon="ep:plus" class="mr-5px" />
            新增配置
          </el-button>
          <el-button @click="fetchBudgetList" :loading="loading">
            <Icon icon="ep:refresh" class="mr-5px" />
            刷新
          </el-button>
        </div>
      </div>
    </ContentWrap>

    <!-- 预算列表 -->
    <ContentWrap>
      <el-table v-loading="loading" :data="budgetList" :stripe="true" :show-overflow-tooltip="true">
        <el-table-column label="租户ID" align="center" prop="tenant_id" width="80" />
        <el-table-column label="租户名称" align="center" min-width="120">
          <template #default="{ row }">
            {{ getTenantName(row.tenant_id) }}
          </template>
        </el-table-column>
        <el-table-column label="日限额 (Tokens)" align="center" prop="daily_token_limit" min-width="140">
          <template #default="{ row }">
            <span v-if="row.daily_token_limit > 0">{{ formatNumber(row.daily_token_limit) }}</span>
            <el-tag v-else type="info" size="small">无限制</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="月限额 (Tokens)" align="center" prop="monthly_token_limit" min-width="140">
          <template #default="{ row }">
            <span v-if="row.monthly_token_limit > 0">{{ formatNumber(row.monthly_token_limit) }}</span>
            <el-tag v-else type="info" size="small">无限制</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" width="100">
          <template #default="{ row }">
            <el-tag :type="row.enabled ? 'success' : 'danger'" size="small">
              {{ row.enabled ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="备注" align="center" prop="remark" min-width="150" />
        <el-table-column label="更新时间" align="center" prop="update_time" width="180" />
        <el-table-column label="操作" align="center" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewUsage(row.tenant_id)">
              <Icon icon="ep:view" class="mr-3px" />
              查看用量
            </el-button>
            <el-button link type="primary" @click="openDialog(row)">
              <Icon icon="ep:edit" class="mr-3px" />
              编辑
            </el-button>
            <el-button link type="danger" @click="handleDelete(row.tenant_id)">
              <Icon icon="ep:delete" class="mr-3px" />
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <Pagination
        v-model:page="queryParams.page"
        v-model:limit="queryParams.pageSize"
        :total="total"
        @pagination="fetchBudgetList"
      />
    </ContentWrap>

    <!-- 编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="500px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="formData" :rules="formRules" label-width="120px">
        <el-form-item label="租户" prop="tenant_id">
          <el-select
            v-model="formData.tenant_id"
            :disabled="isEdit"
            placeholder="请选择租户"
            filterable
            style="width: 100%"
            :loading="tenantLoading"
          >
            <el-option
              v-for="tenant in tenantList"
              :key="tenant.id"
              :label="`${tenant.name} (ID: ${tenant.id})`"
              :value="tenant.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="日限额 (Tokens)" prop="daily_token_limit">
          <el-input-number
            v-model="formData.daily_token_limit"
            :min="0"
            :step="10000"
            placeholder="0 表示无限制"
            style="width: 100%"
          />
          <div class="form-tip">0 = 无限制，建议设置 10000 ~ 1000000</div>
        </el-form-item>
        <el-form-item label="月限额 (Tokens)" prop="monthly_token_limit">
          <el-input-number
            v-model="formData.monthly_token_limit"
            :min="0"
            :step="100000"
            placeholder="0 表示无限制"
            style="width: 100%"
          />
          <div class="form-tip">0 = 无限制，建议设置 100000 ~ 10000000</div>
        </el-form-item>
        <el-form-item label="启用限制" prop="enabled">
          <el-switch v-model="formData.enabled" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input
            v-model="formData.remark"
            type="textarea"
            :rows="2"
            placeholder="可选，如：VIP租户、测试租户"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <!-- 用量详情对话框 -->
    <el-dialog
      v-model="usageDialogVisible"
      title="租户用量详情"
      width="600px"
      destroy-on-close
    >
      <div v-loading="usageLoading" class="usage-detail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="租户ID">{{ usageData.tenant_id }}</el-descriptions-item>
          <el-descriptions-item label="配置状态">
            <el-tag :type="usageData.budget?.enabled ? 'success' : 'warning'" size="small">
              {{ usageData.budget?.enabled ? '已启用限制' : '未启用限制' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="日限额">
            {{ usageData.budget?.daily_token_limit > 0 ? formatNumber(usageData.budget.daily_token_limit) : '无限制' }}
          </el-descriptions-item>
          <el-descriptions-item label="月限额">
            {{ usageData.budget?.monthly_token_limit > 0 ? formatNumber(usageData.budget.monthly_token_limit) : '无限制' }}
          </el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">今日用量</el-divider>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="总 Tokens">{{ formatNumber(usageData.daily_usage?.total_tokens || 0) }}</el-descriptions-item>
          <el-descriptions-item label="请求次数">{{ usageData.daily_usage?.total_requests || 0 }}</el-descriptions-item>
          <el-descriptions-item label="输入 Tokens">{{ formatNumber(usageData.daily_usage?.total_prompt_tokens || 0) }}</el-descriptions-item>
          <el-descriptions-item label="输出 Tokens">{{ formatNumber(usageData.daily_usage?.total_completion_tokens || 0) }}</el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">本月用量</el-divider>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="总 Tokens">{{ formatNumber(usageData.monthly_usage?.total_tokens || 0) }}</el-descriptions-item>
          <el-descriptions-item label="请求次数">{{ usageData.monthly_usage?.total_requests || 0 }}</el-descriptions-item>
          <el-descriptions-item label="输入 Tokens">{{ formatNumber(usageData.monthly_usage?.total_prompt_tokens || 0) }}</el-descriptions-item>
          <el-descriptions-item label="输出 Tokens">{{ formatNumber(usageData.monthly_usage?.total_completion_tokens || 0) }}</el-descriptions-item>
        </el-descriptions>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, FormInstance, FormRules } from 'element-plus'
import { getBudgetList, getTenantBudget, saveTenantBudget, deleteTenantBudget, TenantBudgetVO } from '@/api/bio-ai/tokenUsage'
import { getTenantPage, TenantVO } from '@/api/system/tenant'

defineOptions({ name: 'BudgetManagement' })

const loading = ref(false)
const submitting = ref(false)
const usageLoading = ref(false)
const tenantLoading = ref(false)
const budgetList = ref<TenantBudgetVO[]>([])
const tenantList = ref<TenantVO[]>([])
const tenantMap = ref<Map<number, string>>(new Map())
const total = ref(0)
const dialogVisible = ref(false)
const usageDialogVisible = ref(false)
const isEdit = ref(false)

const queryParams = reactive({
  page: 1,
  pageSize: 20
})

const formRef = ref<FormInstance>()
const formData = ref<TenantBudgetVO>({
  tenant_id: 1,
  daily_token_limit: 0,
  monthly_token_limit: 0,
  enabled: true,
  remark: ''
})

const usageData = ref<any>({})

const formRules: FormRules = {
  tenant_id: [{ required: true, message: '请输入租户ID', trigger: 'blur' }],
  daily_token_limit: [{ required: true, message: '请输入日限额', trigger: 'blur' }],
  monthly_token_limit: [{ required: true, message: '请输入月限额', trigger: 'blur' }]
}

const dialogTitle = ref('新增预算配置')

const formatNumber = (num: number): string => {
  if (num >= 1000000) {
    return (num / 1000000).toFixed(2) + 'M'
  } else if (num >= 1000) {
    return (num / 1000).toFixed(1) + 'K'
  }
  return num.toLocaleString()
}

const fetchBudgetList = async () => {
  loading.value = true
  try {
    const data = await getBudgetList(queryParams.page, queryParams.pageSize)
    budgetList.value = data.items || []
    total.value = data.total || 0
  } catch (error) {
    ElMessage.error('获取预算列表失败')
  } finally {
    loading.value = false
  }
}

const openDialog = (row: TenantBudgetVO | null) => {
  if (row) {
    isEdit.value = true
    dialogTitle.value = '编辑预算配置'
    formData.value = { ...row }
  } else {
    isEdit.value = false
    dialogTitle.value = '新增预算配置'
    formData.value = {
      tenant_id: 1,
      daily_token_limit: 0,
      monthly_token_limit: 0,
      enabled: true,
      remark: ''
    }
  }
  dialogVisible.value = true
}

const handleSubmit = async () => {
  const valid = await formRef.value?.validate()
  if (!valid) return

  submitting.value = true
  try {
    const success = await saveTenantBudget(formData.value)
    if (success) {
      ElMessage.success('保存成功')
      dialogVisible.value = false
      fetchBudgetList()
    } else {
      ElMessage.error('保存失败')
    }
  } catch (error) {
    ElMessage.error('保存失败')
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (tenantId: number) => {
  try {
    await ElMessageBox.confirm(`确定要删除租户 ${tenantId} 的预算配置吗？删除后该租户将变为无限制。`, '提示', {
      type: 'warning'
    })
    const success = await deleteTenantBudget(tenantId)
    if (success) {
      ElMessage.success('删除成功')
      fetchBudgetList()
    } else {
      ElMessage.error('删除失败')
    }
  } catch (error) {
    // 用户取消
  }
}

const viewUsage = async (tenantId: number) => {
  usageDialogVisible.value = true
  usageLoading.value = true
  usageData.value = { tenant_id: tenantId }
  try {
    const data = await getTenantBudget(tenantId)
    usageData.value = { tenant_id: tenantId, ...data }
  } catch (error) {
    ElMessage.error('获取用量详情失败')
  } finally {
    usageLoading.value = false
  }
}

const fetchTenantList = async () => {
  tenantLoading.value = true
  try {
    const res = await getTenantPage({ pageNo: 1, pageSize: 100 })
    if (res && res.list) {
      tenantList.value = res.list
      // Build tenant map for quick lookup
      tenantMap.value = new Map()
      res.list.forEach((t: TenantVO) => {
        tenantMap.value.set(t.id, t.name)
      })
    }
  } catch (error) {
    console.error('获取租户列表失败', error)
  } finally {
    tenantLoading.value = false
  }
}

const getTenantName = (tenantId: number): string => {
  return tenantMap.value.get(tenantId) || `租户 ${tenantId}`
}

onMounted(() => {
  fetchTenantList()
  fetchBudgetList()
})
</script>

<style scoped lang="scss">
.budget-management {
  padding: 0;
}

.header-section {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.page-title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  display: flex;
  align-items: center;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.form-tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  margin-top: 4px;
}

.usage-detail {
  min-height: 200px;
}

:deep(.el-descriptions) {
  margin-bottom: 16px;
}

:deep(.el-divider) {
  margin: 20px 0 16px;
}
</style>
