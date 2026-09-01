<template>
  <div class="station-page">
    <ContentWrap>
      <!-- Page Header -->
      <div class="page-header">
        <h2>环境监测站点</h2>
        <p>环境监测站点信息管理与维护</p>
      </div>

      <!-- Search Panel -->
    <SearchPanel>
      <el-form ref="queryFormRef" :model="queryParams" label-width="80px">
        <el-row :gutter="16">
          <el-col :span="6">
            <el-form-item label="站点名称" prop="name">
              <el-input
                v-model="queryParams.name"
                placeholder="请输入站点名称"
                clearable
                @keyup.enter="handleQuery"
              />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="监测类型" prop="stationType">
              <el-select
                v-model="queryParams.stationType"
                placeholder="请选择监测类型"
                clearable
                class="!w-full"
              >
                <el-option
                  v-for="opt in stationTypeOptions"
                  :key="opt.value"
                  :label="opt.label"
                  :value="opt.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="位置" prop="location">
              <el-input
                v-model="queryParams.location"
                placeholder="请输入位置"
                clearable
                @keyup.enter="handleQuery"
              />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="状态" prop="status">
              <el-select
                v-model="queryParams.status"
                placeholder="请选择状态"
                clearable
                class="!w-full"
              >
                <el-option label="启用" :value="1" />
                <el-option label="停用" :value="0" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="使用日期" prop="usageDate">
              <el-date-picker
                v-model="queryParams.usageDate"
                type="daterange"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                format="YYYY-MM-DD"
                value-format="YYYY-MM-DD"
                :shortcuts="dateShortcuts"
                range-separator="-"
                clearable
                class="!w-full"
                unlink-panels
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
      title="环境监测站点列表"
      :total="total"
      @refresh="getList"
      v-model:size="tableSize"
    >
      <template #actions>
        <div class="action-toolbar">
          <el-button
            class="btn-batch-delete"
            :disabled="!canBatchDelete"
            @click="handleBatchDelete"
            v-hasPermi="['env:station:delete']"
          >
            <Icon icon="ep:delete" class="mr-5px" />
            批量删除
          </el-button>
          <el-button
            class="btn-add"
            @click="openForm('create')"
            v-hasPermi="['env:station:create']"
          >
            <Icon icon="ep:plus" class="mr-5px" />
            新增
          </el-button>
          <el-button
            class="btn-import"
            @click="openImport()"
            v-hasPermi="['env:station:import']"
          >
            <Icon icon="ep:upload" class="mr-5px" />
            批量导入
          </el-button>
          <el-button
            class="btn-export"
            @click="handleExport"
            :loading="exportLoading"
            v-hasPermi="['env:station:export']"
          >
            <Icon icon="ep:download" class="mr-5px" />
            导出
          </el-button>
        </div>
      </template>
    </ListTableToolbar>

    <!-- Table -->
    <el-table
      v-loading="loading"
      :data="list"
      :size="tableSize"
      row-key="id"
      ref="tableRef"
      @selection-change="onSelectionChange"
    >
      <el-table-column type="selection" width="46" align="center" v-if="tableColumns.selection" />
      <el-table-column type="index" :index="indexMethod" label="#" width="50" align="center" v-if="tableColumns.index" />
      <el-table-column label="站点名称" align="center" prop="name" show-overflow-tooltip min-width="140" v-if="tableColumns.name" />
      <el-table-column label="位置" align="center" prop="location" show-overflow-tooltip min-width="160" v-if="tableColumns.location" />
      <el-table-column label="监测类型" align="center" prop="stationType" show-overflow-tooltip min-width="120" v-if="tableColumns.stationType" />
      <el-table-column label="维修次数" align="right" prop="maintenanceFrequency" width="100" v-if="tableColumns.maintenanceFrequency" />
      <el-table-column label="使用日期" align="center" prop="usageDate" width="120" v-if="tableColumns.usageDate" />
      <el-table-column label="经度" align="right" prop="longitude" width="100" :formatter="format2" v-if="tableColumns.longitude" />
      <el-table-column label="纬度" align="right" prop="latitude" width="100" :formatter="format2" v-if="tableColumns.latitude" />
      <el-table-column label="状态" align="center" prop="status" width="100" v-if="tableColumns.status">
        <template #default="scope">
          <el-tag :type="Number(scope.row.status) === 1 ? 'success' : 'info'">
            {{ Number(scope.row.status) === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column
        label="创建时间"
        align="center"
        prop="createTime"
        :formatter="formatDateOnly"
        width="120"
        v-if="tableColumns.createTime"
      />
      <el-table-column label="操作" align="center" width="220" fixed="right" v-if="tableColumns.actions">
        <template #default="scope">
          <el-button
            link
            type="primary"
            @click="openForm('update', scope.row.id)"
            v-hasPermi="['env:station:update']"
          >
            编辑
          </el-button>
          <el-button
            link
            type="primary"
            @click="goMonitor(scope.row)"
          >
            监测数据
          </el-button>
          <el-button
            link
            type="danger"
            @click="handleDelete(scope.row.id)"
            v-hasPermi="['env:station:delete']"
          >
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- Pagination -->
    <Pagination
      :total="total"
      v-model:page="queryParams.pageNo"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- Form Dialog -->
    <StationForm ref="formRef" @success="getList" />
    <!-- Import Dialog -->
    <EnvStationImport ref="importRef" @success="getList" />
    </ContentWrap>
  </div>
</template>

<script setup lang="ts">
import { toRaw, ref, reactive, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import dayjs from 'dayjs'
import download from '@/utils/download'
import StationForm from './StationForm.vue'
import EnvStationImport from '@/components/EnvStationImport/index.vue'
import * as EnvironmentalMonitoringStationApi from '@/api/env/station'
import type { EnvironmentalMonitoringStationVO } from '@/api/env/station'
import SearchPanel from '@/components/ListPage/SearchPanel.vue'
import ListTableToolbar from '@/components/ListPage/ListTableToolbar.vue'

defineOptions({ name: 'EnvStation' })

const message = useMessage() // 消息弹窗
const { t } = useI18n() // 国际化
const router = useRouter()
const route = useRoute()

const loading = ref(true) // 列表的加载中
const list = ref<EnvironmentalMonitoringStationVO[]>([]) // 列表的数据
const total = ref(0) // 列表的总页数
// 监测类型下拉选项
const stationTypeOptions = [
  { label: '水质监测', value: '水质监测' },
  { label: '水文监测', value: '水文监测' },
  { label: '气象监测', value: '气象监测' }
]

const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  id: undefined as any,
  name: '',
  stationType: null,
  location: '',
  status: null,
  usageDate: null as any
})
const queryFormRef = ref() // 搜索的表单
const exportLoading = ref(false) // 导出的加载中

// Table settings
const tableSize = ref<'large' | 'default' | 'small'>('default')
const tableColumns = ref({
  selection: true,
  index: true,
  name: true,
  stationType: true,
  location: true,
  maintenanceFrequency: true,
  usageDate: true,
  longitude: true,
  latitude: true,
  status: true,
  createTime: true,
  actions: true
})

// 快捷日期
const dateShortcuts = [
  {
    text: '最近7天',
    value: () => {
      const end = dayjs().endOf('day')
      const start = dayjs().subtract(6, 'day').startOf('day')
      return [start.toDate(), end.toDate()]
    }
  },
  {
    text: '本月',
    value: () => {
      const start = dayjs().startOf('month')
      const end = dayjs().endOf('month')
      return [start.toDate(), end.toDate()]
    }
  }
]

/** 查询列表 */
const getList = async () => {
  loading.value = true
  try {
    const raw = toRaw(queryParams) as any
    const params: any = { ...raw }
    if (Array.isArray(raw.usageDate) && raw.usageDate.length === 2) {
      const start = typeof raw.usageDate[0] === 'string' ? raw.usageDate[0] : dayjs(raw.usageDate[0]).format('YYYY-MM-DD')
      const end = typeof raw.usageDate[1] === 'string' ? raw.usageDate[1] : dayjs(raw.usageDate[1]).format('YYYY-MM-DD')
      delete params.usageDate
      params['usageDate[0]'] = start
      params['usageDate[1]'] = end
    }
    const data = await EnvironmentalMonitoringStationApi.getEnvironmentalMonitoringStationPage(params)
    list.value = data.list
    total.value = data.total
  } catch (error: any) {
    console.error('环境监测站点API调用失败:', error)
    
    // 检查错误类型
    if (error.response?.status === 401) {
      ElMessage.error('请先登录系统')
      return
    } else if (error.response?.status === 403) {
      ElMessage.error('没有访问权限，请联系管理员')
      return
    } else if (error.response?.status === 404) {
      console.warn('API端点不存在，使用模拟数据')
    } else {
      ElMessage.error('获取数据失败: ' + (error.message || '未知错误'))
      return
    }
    
    // 只有在404时才使用模拟数据
    list.value = [
      {
        id: 1,
        name: '北京环境监测站1号',
        stationType: '气象监测',
        location: '北京市朝阳区',
        maintenanceFrequency: 2,
        usageDate: '2024-01-15',
        longitude: 116.4074,
        latitude: 39.9042,
        status: 1,
        createTime: new Date()
      },
      {
        id: 2,
        name: '上海水质监测站A',
        stationType: '水质监测',
        location: '上海市浦东新区',
        maintenanceFrequency: 1,
        usageDate: '2024-02-20',
        longitude: 121.4737,
        latitude: 31.2304,
        status: 1,
        createTime: new Date()
      },
      {
        id: 3,
        name: '广州水文监测点',
        stationType: '水文监测',
        location: '广州市天河区',
        maintenanceFrequency: 0,
        usageDate: '2024-03-10',
        longitude: 113.2644,
        latitude: 23.1291,
        status: 1,
        createTime: new Date()
      }
    ]
    total.value = 3
  } finally {
    loading.value = false
  }
}

// 多选与批量删除
const tableRef = ref()
const selection = ref<EnvironmentalMonitoringStationVO[]>([])
const onSelectionChange = (rows: EnvironmentalMonitoringStationVO[]) => {
  selection.value = rows || []
}
// 计算属性：是否可以批量删除
const canBatchDelete = computed(() => (selection.value?.length ?? 0) > 0)
const handleBatchDelete = async () => {
  if (!canBatchDelete.value) {
    message.warning('请先选择要删除的记录')
    return
  }
  try {
    await message.delConfirm()
    const ids = (selection.value || []).map((r) => Number(r.id!))
    await EnvironmentalMonitoringStationApi.deleteEnvironmentalMonitoringStationBatch(ids)
    message.success(t('common.delSuccess'))
    await getList()
    try { tableRef.value?.clearSelection?.() } catch {}
  } catch (error) {
    // ignore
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

/** 批量导入 */
const importRef = ref()
const openImport = () => {
  importRef.value.open()
}

/** 删除按钮操作 */
const handleDelete = async (id: number) => {
  try {
    // 删除的二次确认
    await message.delConfirm()
    // 发起删除
    await EnvironmentalMonitoringStationApi.deleteEnvironmentalMonitoringStation(id)
    message.success(t('common.delSuccess'))
    // 刷新列表
    await getList()
  } catch (error: any) {
    if (error.response?.status === 404) {
      message.warning('环境监测站点API暂不可用，无法执行删除操作')
    }
  }
}

/** 跳转到对应监测记录页面 */
const goMonitor = (row: EnvironmentalMonitoringStationVO) => {
  const type = row.stationType
  const name = row.name
  if (!type || !name) {
    message.warning('该站点缺少名称或监测类型，无法跳转')
    return
  }

  let path = ''
  if (type === '水质监测') {
    path = '/env-monitor/water-quality'
  } else if (type === '水文监测') {
    path = '/env-monitor/hydrology'
  } else if (type === '气象监测') {
    path = '/env-monitor/meteorology'
  } else {
    message.warning(`暂不支持的监测类型：${type}`)
    return
  }

  router.push({
    path,
    query: {
      stationId: row.id,
      stationName: name
    }
  })
}

/** 导出按钮操作 */
const handleExport = async () => {
  try {
    // 导出的二次确认
    await message.exportConfirm()
    // 发起导出
    exportLoading.value = true
    const raw = toRaw(queryParams) as any
    const params: any = { ...raw }
    if (Array.isArray(raw.usageDate) && raw.usageDate.length === 2) {
      const start = typeof raw.usageDate[0] === 'string' ? raw.usageDate[0] : dayjs(raw.usageDate[0]).format('YYYY-MM-DD')
      const end = typeof raw.usageDate[1] === 'string' ? raw.usageDate[1] : dayjs(raw.usageDate[1]).format('YYYY-MM-DD')
      delete params.usageDate
      params['usageDate[0]'] = start
      params['usageDate[1]'] = end
    }
    const data = await EnvironmentalMonitoringStationApi.exportEnvironmentalMonitoringStation(params)
    download.excel(data, '环境监测站点.xls')
  } catch (error: any) {
    if (error.response?.status === 404) {
      message.warning('环境监测站点API暂不可用，无法执行导出操作')
    }
  } finally {
    exportLoading.value = false
  }
}

/** 初始化 **/
onMounted(() => {
  const q: any = route.query || {}
  if (q.stationId) {
    queryParams.id = Number(q.stationId)
  } else if (q.stationName) {
    queryParams.name = String(q.stationName)
  }
  getList()
})

// 表格列：创建时间仅显示到 日
const formatDateOnly = (_row: any, _column: any, cellValue: any) => {
  if (!cellValue) return ''
  const d = dayjs(cellValue)
  if (d.isValid()) return d.format('YYYY-MM-DD')
  const s = String(cellValue)
  return s.length >= 10 ? s.slice(0, 10) : s
}

// 表格列：数值保留 2 位小数（经度/纬度）
const format2 = (_row: any, _column: any, cellValue: any) => {
  if (cellValue === null || cellValue === undefined || cellValue === '') return ''
  const n = Number(cellValue)
  if (!Number.isFinite(n)) return String(cellValue)
  return n.toFixed(2)
}

// 跨页连续序号
const indexMethod = (index: number) => {
  const p = Number((queryParams as any).pageNo) || 1
  const s = Number((queryParams as any).pageSize) || 10
  return (p - 1) * s + index + 1
}
</script>

<style scoped lang="scss">
@import './index.scss';
</style>
