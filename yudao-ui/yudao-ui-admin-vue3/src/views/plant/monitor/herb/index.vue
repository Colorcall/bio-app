<template>
  <div class="app-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <h2>草本层监测管理</h2>
      <p>植物监测系统 - 草本层监测管理</p>
    </div>


    <!-- 搜索和筛选区域 -->
    <SearchPanel :show-advanced-toggle="false">
      <el-form
        :model="queryParams"
        ref="queryFormRef"
        :inline="true"
        label-width="80px"
        class="search-form"
      >
        <el-row :gutter="20">
          <el-col :span="6">
            <el-form-item label="地点名称" prop="placeNameLike">
              <el-input
                v-model="queryParams.placeNameLike"
                placeholder="请输入地点名称"
                clearable
                @keyup.enter="handleQuery"
              />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="样地编号" prop="placeCode">
              <el-input
                v-model="queryParams.placeCode"
                placeholder="请输入样地编号"
                clearable
                @keyup.enter="handleQuery"
              />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="调查日期" prop="monitorTime">
              <el-date-picker
                v-model="queryParams.monitorTime"
                value-format="YYYY-MM-DD"
                type="daterange"
                unlink-panels
                :shortcuts="monitorDateRangeShortcuts"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="调查人员" prop="monitorUser">
              <el-input
                v-model="queryParams.monitorUser"
                placeholder="请输入调查人员"
                clearable
                @keyup.enter="handleQuery"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24" class="search-buttons">
            <el-button type="primary" @click="handleQuery">
              <Icon icon="ep:search" />搜索
            </el-button>
            <el-button @click="resetQuery">
              <Icon icon="ep:refresh" />重置
            </el-button>
          </el-col>
        </el-row>
      </el-form>
    </SearchPanel>

    <!-- 操作栏和数据表格 -->
    <ContentWrap>
      <ListTableToolbar title="监测数据列表" :total="total" v-model="tableSize" @refresh="getList">
        <template #actions>
          <el-button type="primary" @click="openForm('create')">
            <Icon icon="ep:plus" />新增
          </el-button>
          <el-button type="danger" :disabled="!multipleSelection.length" @click="handleBatchDelete">
            <Icon icon="ep:delete" />批量删除
          </el-button>
          <el-button type="success" @click="handleBatchImport">
            <Icon icon="ep:upload" />批量导入
          </el-button>
          <el-button type="warning" @click="handleExport" :loading="exportLoading">
            <Icon icon="ep:download" />导出
          </el-button>
        </template>
      </ListTableToolbar>
      <!-- 数据表格 -->
      <el-table 
        v-loading="loading" 
        :data="list"
        @selection-change="handleSelectionChange"
        class="data-table"
        stripe
        border
        :size="tableSize"
        height="600"
      >
        <el-table-column type="selection" width="50" align="center" fixed="left" />
        <el-table-column label="序号" type="index" width="60" align="center" fixed="left" />
        <el-table-column label="地点名称" align="center" min-width="120" fixed="left" show-overflow-tooltip>
          <template #default="scope">
            {{ scope.row.placeName || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="样地编号" align="center" min-width="100" show-overflow-tooltip>
          <template #default="scope">
            {{ scope.row.placeCode || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="样地面积" align="center" min-width="120" show-overflow-tooltip>
          <template #default="scope">
            {{ getMdField(scope.row, 'plotArea') || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="样方编号" align="center" min-width="100" show-overflow-tooltip>
          <template #default="scope">
            {{ getMdField(scope.row, 'quadratCode') || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="样方长×宽" align="center" min-width="120">
          <template #default="scope">
            <span v-if="getQuadratSize(scope.row)">
              {{ getQuadratSize(scope.row) }}
            </span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="经度" align="center" min-width="140" show-overflow-tooltip>
          <template #default="scope">
            {{ getMdField(scope.row, 'longitudeText') || getMdField(scope.row, 'longitude') || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="纬度" align="center" min-width="140" show-overflow-tooltip>
          <template #default="scope">
            {{ getMdField(scope.row, 'latitudeText') || getMdField(scope.row, 'latitude') || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="海拔(m)" align="center" min-width="110" show-overflow-tooltip>
          <template #default="scope">
            {{ getMdField(scope.row, 'altitudeText') || getMdField(scope.row, 'altitude') || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="调查日期" align="center" min-width="120" sortable>
          <template #default="scope">
            {{ getMonitorDate(scope.row) }}
          </template>
        </el-table-column>
        <el-table-column label="调查人员" align="center" prop="monitorUser" min-width="100" show-overflow-tooltip />
        <el-table-column label="天气" align="center" prop="weather" min-width="80" show-overflow-tooltip />
        <el-table-column label="样方图片" align="center" min-width="120">
          <template #default="scope">
            <div class="image-preview">
              <el-image
                v-if="getSamplePhoto(scope.row)"
                :src="getSamplePhoto(scope.row)"
                :preview-src-list="[getSamplePhoto(scope.row)]"
                fit="cover"
                style="width: 72px; height: 48px; border-radius: 4px; border: 1px solid #ebeef5;"
                lazy
              />
              <span v-else>-</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="物种信息" align="center" min-width="200" show-overflow-tooltip>
          <template #default="scope">
            <span>{{ getSpeciesSummary(scope.row) || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="200" fixed="right">
          <template #default="scope">
            <div class="action-buttons">
              <el-button
                v-if="false"
                type="primary"
                size="small"
                @click="openDetail(scope.row.id)"
              >
                查看
              </el-button>
              <el-button
                type="warning"
                size="small"
                @click="openForm('update', scope.row.id)"
              >
                修改
              </el-button>
              <el-button
                type="danger"
                size="small"
                @click="handleDelete(scope.row.id)"
              >
                删除
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      
      <!-- 分页 -->
      <div class="pagination-wrapper">
        <Pagination
          :total="total"
          v-model:page="queryParams.pageNo"
          v-model:limit="queryParams.pageSize"
          @pagination="getList"
          layout="total, sizes, prev, pager, next, jumper"
          :page-sizes="[10, 20, 50, 100]"
        />
      </div>
    </ContentWrap>
  </div>

  <!-- 对话框(添加、修改、详情) -->
  <PlantMonitorForm ref="formRef" :type="3" @success="handleFormSuccess" />
  <ExportFieldSelector ref="exportFieldSelectorRef" title="选择草本层导出字段" @confirm="handleExportConfirm" />
  <!-- 批量导入对话框 -->
  <PlantBatchImport ref="batchImportRef" layer-type="herb" @success="getList" />
  <!-- 详情对话框 -->
  <HerbMonitorDetail ref="detailRef" />
</template>

<script lang="ts" setup>
import { formatDate } from '@/utils/formatTime'
import * as HerbMonitorApi from '@/api/plant/monitor/herb'
import PlantMonitorForm from '../components/PlantMonitorForm.vue'
import HerbMonitorDetail from './HerbMonitorDetail.vue'
import PlantBatchImport from '@/components/PlantBatchImport/index.vue'
import ExportFieldSelector from '../components/ExportFieldSelector.vue'
import request from '@/config/axios'
import { ElMessageBox } from 'element-plus'
import ContentWrap from '@/components/ContentWrap/src/ContentWrap.vue'
import SearchPanel from '@/components/ListPage/SearchPanel.vue'
import ListTableToolbar from '@/components/ListPage/ListTableToolbar.vue'
import { herbExportFieldGroups } from '../components/config/exportFieldConfig'
import { notifyPlantMonitorRecordChanged } from '@/utils/plantMonitorRecordSync'

defineOptions({ name: 'PlantMonitorHerb' })

const message = useMessage() // 消息弹窗
const { t } = useI18n() // 国际化

const monitorDateRangeShortcuts = [
  {
    text: '最近3个月',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setMonth(start.getMonth() - 3)
      return [start, end]
    }
  },
  {
    text: '最近半年',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setMonth(start.getMonth() - 6)
      return [start, end]
    }
  },
  {
    text: '最近1年',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setFullYear(start.getFullYear() - 1)
      return [start, end]
    }
  },
  {
    text: '最近3年',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setFullYear(start.getFullYear() - 3)
      return [start, end]
    }
  },
  {
    text: '最近5年',
    value: () => {
      const end = new Date()
      const start = new Date()
      start.setFullYear(start.getFullYear() - 5)
      return [start, end]
    }
  }
]

const loading = ref(true) // 列表的加载中
const total = ref(0) // 列表的总页数
const list = ref([]) // 列表的数据
const queryParams = reactive({
  pageNo: 1,
  pageSize: 20,
  type: 3, // 草本层类型过滤，确保分页接口返回本层数据
  placeNameLike: undefined, // 地点名称（模糊查询）
  placeCode: undefined, // 样地编号（用于模糊查询）
  monitorTime: [], // 调查时间范围
  monitorUser: undefined // 调查人员（模糊查询）
})
const queryFormRef = ref() // 搜索的表单
const multipleSelection = ref<any[]>([]) // 多选数据

type TableSize = 'large' | 'default' | 'small'
const tableSize = ref<TableSize>('default')

/** 组装查询参数（日期范围补齐时分秒） */
const buildQuery = () => {
  const p: any = { ...queryParams }
  if (Array.isArray(p.monitorTime) && p.monitorTime.length === 2 && p.monitorTime[0] && p.monitorTime[1]) {
    p.monitorTime = [
      `${p.monitorTime[0]} 00:00:00`,
      `${p.monitorTime[1]} 23:59:59`
    ]
  } else {
    p.monitorTime = undefined
  }
  return p
}

/** 查询列表 */
const getList = async () => {
  loading.value = true
  try {
    const data = await HerbMonitorApi.getHerbMonitorRecordPageApi(buildQuery())
    // 调试：打印返回的分页数据结构
    // 仅输出前两条，避免控制台噪音
    if (process.env.NODE_ENV !== 'production') {
      console.group('[Herb] /plant/monitor-record/page 响应调试')
      console.log('total:', data.total)
      console.log('list length:', Array.isArray(data.list) ? data.list.length : 'N/A')
      console.log('first 2 items:', (data.list || []).slice(0, 2))
      ;(data.list || []).slice(0, 2).forEach((row: any, idx: number) => {
        let md: any = null
        try {
          md = typeof row?.monitorData === 'string' ? JSON.parse(row.monitorData) : row?.monitorData || null
        } catch (e) {
          console.warn(`[Herb] 第${idx + 1}条 monitorData 解析失败:`, e)
        }
        console.log(`[Herb] 第${idx + 1}条 id=`, row?.id, ' type=', row?.type, ' speciesCount(top-level)=', row?.speciesCount)
        console.log(`[Herb] 第${idx + 1}条 monitorData:`, md)
        if (!md) {
          console.warn('[Herb] monitorData 缺失或为空，依赖 monitorData 的列表字段将无法显示')
        }
      })
      console.groupEnd()
    }
    list.value = data.list
    total.value = data.total
    // 预取物种数量/摘要：对缺少顶层字段的记录，主动调用详情接口填充缓存
    try {
      const items: any[] = Array.isArray(data.list) ? data.list : []
      items.forEach((row: any) => {
        if (!row) return
        const hasTopCount = typeof row.speciesCount === 'number'
        const hasTopSummary = typeof row.speciesSummary === 'string' && row.speciesSummary.trim() !== ''
        if (!hasTopCount || !hasTopSummary) {
          if (row.id) fetchSpeciesCount(row.id)
        }
      })
    } catch {}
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
  queryFormRef.value?.resetFields()
  handleQuery()
}

/** 添加/修改操作 */
const formRef = ref()
const openForm = (type: string, id?: number) => {
  formRef.value.open(type, id)
}

/** 详情按钮操作 */
const detailRef = ref()
const openDetail = (id: number) => {
  detailRef.value.open(id)
}

/** 删除按钮操作 */
const handleDelete = async (id: number) => {
  try {
    // 删除的二次确认
    await message.delConfirm()
    // 发起删除
    await HerbMonitorApi.deleteHerbMonitorRecordApi(id)
    notifyPlantMonitorRecordChanged({ action: 'delete', ids: [id], type: 3 })
    message.success(t('common.delSuccess'))
    // 刷新列表
    await getList()
  } catch {}
}

/** 导出相关状态 */
const exportLoading = ref(false)
const exportSelectedIds = ref<number[]>([])

/** 处理表格多选改变 */
const handleSelectionChange = (selection: any[]) => {
  multipleSelection.value = selection
}

/** 批量删除操作 */
const handleBatchDelete = async () => {
  if (multipleSelection.value.length === 0) {
    message.warning('请选择要删除的数据')
    return
  }
  try {
    await message.delConfirm(`确定要删除这 ${multipleSelection.value.length} 条记录吗？`)
    const ids = multipleSelection.value.map((item: any) => item.id)
    await Promise.all(ids.map(id => HerbMonitorApi.deleteHerbMonitorRecordApi(id)))
    notifyPlantMonitorRecordChanged({ action: 'batch-delete', ids, type: 3 })
    message.success(t('common.delSuccess'))
    multipleSelection.value = []
    await getList()
  } catch {}
}

/** 安全获取 monitorData 对象 */
const monitorDataOf = (row: any) => {
  try {
    return typeof row?.monitorData === 'string' ? JSON.parse(row.monitorData) : row?.monitorData || null
  } catch (e) {
    console.warn('解析 monitorData 失败', e)
    return null
  }
}

/** 从行数据/monitorData 读取字段（统一使用 placeName/placeCode 等后端字段） */
const getMdField = (row: any, key: string) => {
  const top = row ? row[key] : undefined
  if (top !== undefined && top !== null && top !== '') return top
  const md = monitorDataOf(row)
  if (!md) return undefined
  const mdVal = md[key]
  return (mdVal !== undefined && mdVal !== null && mdVal !== '') ? mdVal : undefined
}

/** 获取样方尺寸字符串 */
const getQuadratSize = (row: any) => {
  const val = getMdField(row, 'quadratSize')
  return val || '-'
}

/** 获取样方封面图（优先主表 samplePhoto，其次 monitorData.images[0]） */
const getSamplePhoto = (row: any): string | undefined => {
  if (!row) return undefined
  if (row.samplePhoto && String(row.samplePhoto).trim() !== '') return row.samplePhoto
  const md = monitorDataOf(row)
  if (md) {
    if (md.samplePhoto && String(md.samplePhoto).trim() !== '') return md.samplePhoto
    if (Array.isArray(md.images) && md.images.length > 0) {
      const first = md.images[0]
      if (typeof first === 'string') return first
      if (first && typeof first.url === 'string') return first.url
    }
  }
  return undefined
}

const getMonitorDate = (row: any): string => {
  const top = row?.monitorTime
  let val: any = top
  if (!val) {
    const md = monitorDataOf(row)
    val = md?.surveyDate || md?.monitorTime
  }
  if (!val) return '-'
  try {
    let d: Date
    if (typeof val === 'number') {
      d = new Date(val)
    } else if (typeof val === 'string') {
      const s = val.trim()
      if (/^\d+$/.test(s)) {
        d = new Date(Number(s))
      } else {
        const normalized = s.includes(' ') && !s.includes('T') ? s.replace(' ', 'T') : s
        d = new Date(normalized)
      }
    } else if (val instanceof Date) {
      d = val
    } else {
      return '-'
    }
    if (isNaN(d.getTime())) return '-'
    return formatDate(d as Date, 'YYYY-MM-DD') || '-'
  } catch {
    return '-'
  }
}

/** 查看物种信息 */
const viewSpecies = (id: number) => {
  openDetail(id)
}

/** 物种数量缓存：key=recordId, value=count */
const speciesCountCache = ref<Record<number, number>>({})
/** 物种摘要缓存：key=recordId, value=summary */
const speciesSummaryCache = ref<Record<number, string>>({})

/** 异步获取某条记录的物种数量（后备方案：调用详情接口） */
const fetchSpeciesCount = async (recordId: number) => {
  try {
    // 已有缓存直接返回
    if (speciesCountCache.value[recordId] !== undefined) return speciesCountCache.value[recordId]
    // 调用详情接口，读取 speciesData 长度作为数量
    const res = await (HerbMonitorApi as any).getHerbMonitorRecordDetailApi(recordId)
    // axios 封装可能已直接返回 data，也可能为 { data }
    const payload: any = (res && typeof res === 'object' && 'data' in (res as any)) ? (res as any).data : res
    const arr = Array.isArray(payload?.speciesData) ? payload.speciesData : undefined
    const cnt = Array.isArray(arr) ? arr.length : 0
    speciesCountCache.value[recordId] = cnt
    // 同步填充摘要缓存
    if (Array.isArray(arr)) {
      const names = arr
        .map((it: any) => it?.plantNameCn || it?.plantName || it?.plantNameLat || '')
        .filter((s: string) => !!s)
      const n = Math.min(3, names.length)
      let summary = names.slice(0, n).join(', ')
      if (cnt > n) summary = `${summary} +${cnt - n}`
      if (!summary && cnt > 0) summary = `共${cnt}种`
      speciesSummaryCache.value[recordId] = summary
    }
    return cnt
  } catch (e) {
    // 静默失败，避免影响表格渲染
    speciesCountCache.value[recordId] = 0
    return 0
  }
}

/** 获取物种数量（仅使用后端顶层 speciesCount；无则异步详情兜底，不再解析 monitorData.speciesData） */
const getSpeciesCount = (row: any) => {
  // 1) 顶层字段
  if (row && typeof row.speciesCount === 'number') return row.speciesCount
  // 2) 本地缓存
  if (row?.id && speciesCountCache.value[row.id] !== undefined) return speciesCountCache.value[row.id]
  // 3) 兜底：异步详情拉取（当前先返回 0，回填后自动刷新）
  if (row?.id) fetchSpeciesCount(row.id)
  return 0
}

/** 获取物种摘要（仅使用后端 speciesSummary；无则异步详情兜底，不再从 monitorData 解析） */
const getSpeciesSummary = (row: any): string | undefined => {
  // 1) 顶层字段
  if (row && typeof row.speciesSummary === 'string' && row.speciesSummary.trim() !== '') return row.speciesSummary
  // 2) 本地缓存
  if (row?.id && speciesSummaryCache.value[row.id]) return speciesSummaryCache.value[row.id]
  // 3) 兜底：异步详情回填
  if (row?.id) fetchSpeciesCount(row.id)
  return undefined
}

/** 批量导入按钮操作 */
const batchImportRef = ref()
const handleBatchImport = () => {
  batchImportRef.value.open()
}

const exportFieldSelectorRef = ref()

/** 导出按钮操作 */
const handleExport = async () => {
  if (multipleSelection.value.length > 0) {
    try {
      await ElMessageBox.confirm(
        `已勾选 ${multipleSelection.value.length} 条记录，请选择导出范围`,
        '导出范围',
        {
          distinguishCancelAndClose: true,
          confirmButtonText: '仅导出选中记录',
          cancelButtonText: '导出全部查询结果',
          type: 'info'
        }
      )
      exportSelectedIds.value = multipleSelection.value.map((item: any) => item.id)
    } catch (action) {
      if (action === 'cancel') {
        exportSelectedIds.value = []
      } else {
        return
      }
    }
  } else {
    exportSelectedIds.value = []
  }
  exportFieldSelectorRef.value?.open(herbExportFieldGroups)
}

const handleExportConfirm = async (selectedFields: string[]) => {
  exportLoading.value = true
  try {
    const params: any = { type: 3, selectedFields }
    if (exportSelectedIds.value.length > 0) {
      params.ids = exportSelectedIds.value
    } else {
      Object.assign(params, buildQuery())
      params.type = 3
    }
    const searchParams = new URLSearchParams()
    Object.entries(params).forEach(([key, value]) => {
      if (value === undefined || value === null || value === '') return
      if (Array.isArray(value)) {
        value.forEach((item) => {
          if (item !== undefined && item !== null && item !== '') {
            searchParams.append(key, String(item))
          }
        })
        return
      }
      searchParams.append(key, String(value))
    })
    const blob = await request.download<Blob>({
      url: `/plant/monitor-record/export-by-type?${searchParams.toString()}`,
      responseType: 'blob'
    })
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = exportSelectedIds.value.length > 0
      ? `草本层_选中记录导出_${exportSelectedIds.value.length}条.xlsx`
      : '草本层_监测记录导出.xlsx'
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    window.URL.revokeObjectURL(url)
    message.success('已开始下载导出文件')
  } catch (e: any) {
    message.error(e?.message || '导出失败')
  } finally {
    exportLoading.value = false
  }
}

/** 初始化 */
onMounted(() => {
  getList()
})

onActivated(() => {
  getList()
})

/** 表单提交成功后：局部补丁更新 + 重置到第 1 页并刷新列表 */
const handleFormSuccess = (payload?: { id?: number; type?: number; monitorTime?: string }) => {
  try {
    if (payload?.id) {
      const idx = (list.value || []).findIndex((r: any) => r && r.id === payload.id)
      if (idx !== -1) {
        const row: any = { ...(list.value as any[])[idx] }
        if (payload.monitorTime) {
          // 直接更新顶层 monitorTime，getMonitorDate 会自动格式化
          row.monitorTime = payload.monitorTime
          // 同步 monitorData.surveyDate 以防展示读取 monitorData
          try {
            const md = monitorDataOf(row) || {}
            const ymd = String(payload.monitorTime).slice(0, 10)
            md.surveyDate = ymd
            row.monitorData = JSON.stringify(md)
          } catch {}
        }
        ;(list.value as any[])[idx] = row
      }
    }
  } catch {}
  queryParams.pageNo = 1
  getList()
}
</script>

<style scoped>
.app-container {
  padding: 20px;
  background-color: var(--app-bg);
  min-height: 100vh;
}

.page-header {
  margin-bottom: 20px;
  padding: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 8px;
  color: white;
}

.page-header h2 {
  margin: 0 0 8px 0;
  font-size: 24px;
  font-weight: 600;
}

.page-header p {
  margin: 0;
  font-size: 14px;
  opacity: 0.9;
}

.search-card {
  margin-bottom: 20px;
  border-radius: 8px;
}

.search-form {
  padding: 10px 0;
}

.search-buttons {
  text-align: right;
  padding-top: 10px;
}

.table-card {
  border-radius: 8px;
}

.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px solid #e4e7ed;
}

.table-title h3 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.data-count {
  font-size: 14px;
  color: #909399;
  margin-left: 10px;
}

.table-actions {
  display: flex;
  gap: 10px;
}

.data-table {
  border-radius: 6px;
  overflow: hidden;
}

.data-table :deep(.el-table__header-wrapper) {
  background-color: #f8f9fa;
}

.data-table :deep(.el-table__header) {
  background-color: #f8f9fa;
}

.data-table :deep(.el-table th) {
  background-color: #f8f9fa !important;
  color: #606266;
  font-weight: 600;
  border-bottom: 2px solid #e4e7ed;
}

.data-table :deep(.el-table td) {
  padding: 12px 0;
}

.data-table :deep(.el-table__row:hover > td) {
  background-color: #f5f7fa !important;
}

.action-buttons {
  display: flex;
  gap: 5px;
  justify-content: center;
  flex-wrap: wrap;
}

.action-buttons .el-button {
  margin: 0;
  padding: 5px 10px;
  font-size: 12px;
}

.pagination-wrapper {
  margin-top: 20px;
  display: flex;
  justify-content: center;
  padding: 20px 0;
  border-top: 1px solid #e4e7ed;
}

/* 响应式设计 */
@media (max-width: 1200px) {
  .table-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 15px;
  }
  
  .table-actions {
    width: 100%;
    justify-content: flex-start;
    flex-wrap: wrap;
  }
}

@media (max-width: 768px) {
  .app-container {
    padding: 10px;
  }
  
  .search-form :deep(.el-row) {
    margin: 0;
  }
  
  .search-form :deep(.el-col) {
    margin-bottom: 10px;
  }
  
  .data-table {
    font-size: 12px;
  }
  
  .action-buttons {
    flex-direction: column;
    gap: 2px;
  }
  
  .action-buttons .el-button {
    width: 100%;
    margin: 0;
  }
  
  .image-preview .el-button,
  .species-info .el-button {
    width: 100%;
    font-size: 11px;
  }
}

/* 表格滚动条样式 */
.data-table :deep(.el-table__body-wrapper)::-webkit-scrollbar {
  height: 8px;
}

.data-table :deep(.el-table__body-wrapper)::-webkit-scrollbar-track {
  background: #f1f1f1;
  border-radius: 4px;
}

.data-table :deep(.el-table__body-wrapper)::-webkit-scrollbar-thumb {
  background: #c1c1c1;
  border-radius: 4px;
}

.data-table :deep(.el-table__body-wrapper)::-webkit-scrollbar-thumb:hover {
  background: #a8a8a8;
}

/* 卡片阴影效果 */
.search-card,
.table-card {
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  transition: box-shadow 0.3s ease;
}

.search-card:hover,
.table-card:hover {
  box-shadow: 0 4px 20px 0 rgba(0, 0, 0, 0.15);
}

/* 按钮样式优化 */
.el-button {
  border-radius: 6px;
  font-weight: 500;
}

.el-button--primary {
  background: linear-gradient(135deg, #409eff 0%, #3a8ee6 100%);
  border: none;
}

.el-button--danger {
  background: linear-gradient(135deg, #f56c6c 0%, #e85656 100%);
  border: none;
}

.el-button--warning {
  background: linear-gradient(135deg, #e6a23c 0%, #d4941e 100%);
  border: none;
}

.el-button--success {
  background: linear-gradient(135deg, #67c23a 0%, #5daf34 100%);
  border: none;
}

/* 图片和物种信息按钮样式 */
.image-preview {
  display: flex;
  justify-content: center;
  align-items: center;
}

.image-preview .el-button {
  font-size: 12px;
  padding: 4px 8px;
  border-radius: 4px;
  display: flex;
  align-items: center;
  gap: 4px;
}

.image-preview .el-button:disabled {
  background: #f5f7fa;
  color: #c0c4cc;
  cursor: not-allowed;
}

.species-info {
  display: flex;
  justify-content: center;
  align-items: center;
}

.species-info .el-button {
  font-size: 12px;
  padding: 4px 8px;
  border-radius: 4px;
  display: flex;
  align-items: center;
  gap: 4px;
}
</style>