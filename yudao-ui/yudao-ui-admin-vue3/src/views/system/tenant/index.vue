<template>
  <doc-alert title="SaaS 多租户" url="https://doc.iocoder.cn/saas-tenant/" />

  <ContentWrap>
    <!-- Search Panel -->
    <SearchPanel>
      <el-form ref="queryFormRef" :model="queryParams" label-width="80px">
        <el-row :gutter="16">
          <el-col :span="6">
            <el-form-item label="租户名" prop="name">
              <el-input
                v-model="queryParams.name"
                placeholder="请输入租户名"
                clearable
                @keyup.enter="handleQuery"
              />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="联系人" prop="contactName">
              <el-input
                v-model="queryParams.contactName"
                placeholder="请输入联系人"
                clearable
                @keyup.enter="handleQuery"
              />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="联系手机" prop="contactMobile">
              <el-input
                v-model="queryParams.contactMobile"
                placeholder="请输入联系手机"
                clearable
                @keyup.enter="handleQuery"
              />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="租户状态" prop="status">
              <el-select
                v-model="queryParams.status"
                placeholder="请选择租户状态"
                clearable
                class="!w-full"
              >
                <el-option
                  v-for="dict in getIntDictOptions(DICT_TYPE.COMMON_STATUS)"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="创建时间" prop="createTime">
              <el-date-picker
                v-model="queryParams.createTime"
                value-format="YYYY-MM-DD HH:mm:ss"
                type="daterange"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                :default-time="[new Date('1 00:00:00'), new Date('1 23:59:59')]"
                class="!w-full"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item>
              <el-button type="primary" @click="handleQuery">
                <Icon icon="ep:search" class="mr-5px" />
                搜索
              </el-button>
              <el-button @click="resetQuery">
                <Icon icon="ep:refresh" class="mr-5px" />
                重置
              </el-button>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </SearchPanel>

    <!-- Table Toolbar -->
    <ListTableToolbar
      title="租户列表"
      :total="total"
      @refresh="getList"
      v-model:size="tableSize"
      v-model:columns="tableColumns"
    >
      <template #actions>
        <el-button
          type="primary"
          @click="openForm('create')"
          v-hasPermi="['system:tenant:create']"
        >
          <Icon icon="ep:plus" class="mr-5px" />
          新增
        </el-button>
        <el-button
          type="success"
          plain
          @click="handleExport"
          :loading="exportLoading"
          v-hasPermi="['system:tenant:export']"
        >
          <Icon icon="ep:download" class="mr-5px" />
          导出
        </el-button>
      </template>
    </ListTableToolbar>

    <!-- Table -->
    <el-table v-loading="loading" :data="list" :size="tableSize">
      <el-table-column label="租户编号" align="center" prop="id" v-if="colVisible.id" />
      <el-table-column label="Logo" align="center" prop="logo" width="110" v-if="colVisible.logo">
        <template #default="scope">
          <img
            v-if="scope.row.logo"
            :src="scope.row.logo"
            alt="logo"
            style="height: 24px; max-width: 88px; object-fit: contain;"
          />
          <span v-else>—</span>
        </template>
      </el-table-column>
      <el-table-column label="租户名" align="center" prop="name" v-if="colVisible.name" />
      <el-table-column label="租户套餐" align="center" prop="packageId" v-if="colVisible.packageId">
        <template #default="scope">
          <el-tag v-if="scope.row.packageId === 0" type="danger">系统租户</el-tag>
          <template v-else v-for="item in packageList">
            <el-tag type="success" :key="item.id" v-if="item.id === scope.row.packageId">
              {{ item.name }}
            </el-tag>
          </template>
        </template>
      </el-table-column>
      <el-table-column label="联系人" align="center" prop="contactName" v-if="colVisible.contactName" />
      <el-table-column label="联系手机" align="center" prop="contactMobile" v-if="colVisible.contactMobile" />
      <el-table-column label="账号额度" align="center" prop="accountCount" v-if="colVisible.accountCount">
        <template #default="scope">
          <el-tag>{{ scope.row.accountCount }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column
        label="过期时间"
        align="center"
        prop="expireTime"
        width="180"
        :formatter="dateFormatter"
        v-if="colVisible.expireTime"
      />
      <el-table-column label="绑定域名" align="center" prop="website" width="180" v-if="colVisible.website" />
      <el-table-column label="租户状态" align="center" prop="status" v-if="colVisible.status">
        <template #default="scope">
          <dict-tag :type="DICT_TYPE.COMMON_STATUS" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column
        label="创建时间"
        align="center"
        prop="createTime"
        width="180"
        :formatter="dateFormatter"
        v-if="colVisible.createTime"
      />
      <el-table-column label="操作" align="center" min-width="110" fixed="right" v-if="colVisible.actions">
        <template #default="scope">
          <el-button
            link
            type="primary"
            @click="openForm('update', scope.row.id)"
            v-hasPermi="['system:tenant:update']"
          >
            编辑
          </el-button>
          <el-button
            link
            type="success"
            @click="handleCreateDbUser(scope.row.id, scope.row.name)"
            v-hasPermi="['system:tenant:update']"
          >
            创建DB用户
          </el-button>
          <el-button
            link
            type="warning"
            @click="handleViewDbUsers(scope.row.id, scope.row.name)"
            v-hasPermi="['system:tenant:query']"
          >
            查看DB用户
          </el-button>
          <el-button
            link
            type="danger"
            @click="handleDelete(scope.row.id)"
            v-hasPermi="['system:tenant:delete']"
          >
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
  <TenantForm ref="formRef" @success="getList" />

  <!-- DB用户管理弹窗 -->
  <TenantDbUserDialog ref="dbUserDialogRef" />
</template>
<script lang="ts" setup>
import { ElMessageBox } from 'element-plus'
import { DICT_TYPE, getIntDictOptions } from '@/utils/dict'
import { dateFormatter } from '@/utils/formatTime'
import download from '@/utils/download'
import * as TenantApi from '@/api/system/tenant'
import * as TenantPackageApi from '@/api/system/tenantPackage'
import TenantForm from './TenantForm.vue'
import TenantDbUserDialog from './TenantDbUserDialog.vue'
import SearchPanel from '@/components/ListPage/SearchPanel.vue'
import ListTableToolbar from '@/components/ListPage/ListTableToolbar.vue'

defineOptions({ name: 'SystemTenant' })

const message = useMessage() // 消息弹窗
const { t } = useI18n() // 国际化

const loading = ref(true) // 列表的加载中
const total = ref(0) // 列表的总页数
const list = ref([]) // 列表的数据
const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  name: undefined,
  contactName: undefined,
  contactMobile: undefined,
  status: undefined,
  createTime: []
})
const queryFormRef = ref() // 搜索的表单
const exportLoading = ref(false) // 导出的加载中
const packageList = ref([] as TenantPackageApi.TenantPackageVO[]) //租户套餐列表

// Table settings
const tableSize = ref<'large' | 'default' | 'small'>('default')
const tableColumns = ref([
  { key: 'id', label: '租户编号', visible: true },
  { key: 'logo', label: 'Logo', visible: true },
  { key: 'name', label: '租户名', visible: true },
  { key: 'packageId', label: '租户套餐', visible: true },
  { key: 'contactName', label: '联系人', visible: true },
  { key: 'contactMobile', label: '联系手机', visible: true },
  { key: 'accountCount', label: '账号额度', visible: true },
  { key: 'expireTime', label: '过期时间', visible: true },
  { key: 'website', label: '绑定域名', visible: true },
  { key: 'status', label: '租户状态', visible: true },
  { key: 'createTime', label: '创建时间', visible: true },
  { key: 'actions', label: '操作', visible: true, disabled: true }
])
const colVisible = computed(() => {
  const map: Record<string, boolean> = {}
  tableColumns.value.forEach((c) => (map[c.key] = c.visible))
  return map
})

/** 查询列表 */
const getList = async () => {
  loading.value = true
  try {
    const data = await TenantApi.getTenantPage(queryParams)
    list.value = data.list
    total.value = data.total
  } finally {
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
  queryFormRef.value.resetFields()
  handleQuery()
}

/** 添加/修改操作 */
const formRef = ref()
const openForm = (type: string, id?: number) => {
  formRef.value.open(type, id)
}

/** 删除按钮操作 */
const handleDelete = async (id: number) => {
  try {
    // 删除的二次确认
    await message.delConfirm()
    // 发起删除
    await TenantApi.deleteTenant(id)
    message.success(t('common.delSuccess'))
    // 刷新列表
    await getList()
  } catch {}
}

/** 为租户创建数据库用户 */
const handleCreateDbUser = async (id: number, name: string) => {
  try {
    await message.confirm(`确认为租户「${name}」创建数据库用户？`)
    const res = await TenantApi.createTenantDbUser(id)
    if (res && res.dbUsername) {
      await ElMessageBox.alert(
        `<div style="line-height:2">
          <p><b>用户名：</b><code>${res.dbUsername}</code></p>
          <p><b>密　码：</b><code>${res.dbPassword}</code></p>
          <p><b>主　机：</b><code>${res.dbHost}</code></p>
          <p><b>数据库：</b><code>ruoyi-vue-pro</code></p>
          <p style="color:#E6A23C;margin-top:8px">⚠ 请妥善保存密码，关闭后可通过「查看DB用户」再次查看</p>
        </div>`,
        `租户「${name}」数据库用户创建成功`,
        { dangerouslyUseHTMLString: true, confirmButtonText: '已复制保存' }
      )
    } else {
      message.success(`租户「${name}」数据库用户创建成功`)
    }
  } catch {}
}

/** DB用户管理弹窗 */
const dbUserDialogRef = ref()
const handleViewDbUsers = (tenantId: number, tenantName: string) => {
  dbUserDialogRef.value.open(tenantId, tenantName)
}

/** 导出按钮操作 */
const handleExport = async () => {
  try {
    // 导出的二次确认
    await message.exportConfirm()
    // 发起导出
    exportLoading.value = true
    const data = await TenantApi.exportTenant(queryParams)
    download.excel(data, '租户列表.xls')
  } catch {
  } finally {
    exportLoading.value = false
  }
}

/** 初始化 **/
onMounted(async () => {
  await getList()
  packageList.value = await TenantPackageApi.getTenantPackageList()
})
</script>
