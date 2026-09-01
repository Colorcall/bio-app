<template>
  <div>
    <div class="page-header">
      <h2>真菌名录</h2>
      <p>名录信息管理 - 真菌物种名录数据管理，包括物种信息、分类体系、图片资源等</p>
    </div>
    <SearchPanel v-model:advanced="advanced">
      <template #default="{ advanced: adv }">
        <el-form ref="queryFormRef" :model="queryParams" :inline="true" label-width="84px" class="nowrap-form-labels">
          <el-form-item label="真菌名称" prop="chineseName">
            <el-input v-model="queryParams.chineseName" placeholder="请输入真菌名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="拉丁名" prop="speciesNameLatin">
            <el-input v-model="queryParams.speciesNameLatin" placeholder="请输入拉丁名" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <template v-if="adv">
            <el-form-item label="门" prop="phylumName">
              <el-select v-model="queryParams.phylumName" placeholder="请选择门" clearable style="width: 120px">
                <el-option v-for="item in phylumOptions" :key="item.id" :label="item.name" :value="item.name" />
              </el-select>
            </el-form-item>
            <el-form-item label="纲" prop="className">
              <el-select v-model="queryParams.className" placeholder="请选择纲" clearable style="width: 120px">
                <el-option v-for="item in classOptions" :key="item.id" :label="item.name" :value="item.name" />
              </el-select>
            </el-form-item>
            <el-form-item label="目" prop="orderName">
              <el-select v-model="queryParams.orderName" placeholder="请选择目" clearable style="width: 120px">
                <el-option v-for="item in orderOptions" :key="item.id" :label="item.name" :value="item.name" />
              </el-select>
            </el-form-item>
            <el-form-item label="科" prop="familyName">
              <el-select v-model="queryParams.familyName" placeholder="请选择科" clearable style="width: 120px">
                <el-option v-for="item in familyOptions" :key="item.id" :label="item.name" :value="item.name" />
              </el-select>
            </el-form-item>
            <el-form-item label="属" prop="genusName">
              <el-select v-model="queryParams.genusName" placeholder="请选择属" clearable style="width: 120px">
                <el-option v-for="item in genusOptions" :key="item.id" :label="item.name" :value="item.name" />
              </el-select>
            </el-form-item>
            <el-form-item label="创建日期" prop="createTime">
              <el-date-picker
                v-model="queryParams.createTime"
                type="daterange"
                value-format="YYYY-MM-DD HH:mm:ss"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                :default-time="[new Date(2000, 1, 1, 0, 0, 0), new Date(2000, 1, 1, 23, 59, 59)]"
              />
            </el-form-item>
          </template>
          <el-form-item>
            <el-button type="primary" @click="handleQuery">
              <Icon icon="ep:search" class="mr-5px" /> 查询
            </el-button>
            <el-button type="default" @click="resetQuery">
              <Icon icon="ep:refresh" class="mr-5px" /> 重置
            </el-button>
          </el-form-item>
        </el-form>
      </template>
    </SearchPanel>

    <!-- 列表 -->
    <ContentWrap>
      <ListTableToolbar
        title="真菌列表"
        :total="total"
        v-model="tableSize"
        :show-column-setting="true"
        :columns="columns"
        @update:columns="onColumnsUpdate"
        @refresh="getList"
      >
        <template #actions>
          <el-button type="primary" @click="openForm('create')" v-hasPermi="['bio:fungi:create']">
            <Icon icon="ep:plus" class="mr-5px" /> 新增
          </el-button>
          <el-button type="success" @click="handleImport" v-hasPermi="['bio:fungi:import']">
            <Icon icon="ep:upload" class="mr-5px" /> 导入
          </el-button>
          <el-button type="danger" @click="handleDelete(undefined, true)" :disabled="multiple" v-hasPermi="['bio:fungi:delete']">
            <Icon icon="ep:delete" class="mr-5px" /> 批量删除
          </el-button>
          <el-button type="success" @click="handleExport" :loading="exportLoading" v-hasPermi="['bio:fungi:export']">
            <Icon icon="ep:download" class="mr-5px" /> 导出
          </el-button>
          <el-button type="warning" @click="handleBatchUploadImages" v-hasPermi="['bio:fungi:batch-upload']">
            <Icon icon="ep:picture" class="mr-5px" /> 批量上传图片
          </el-button>
        </template>
      </ListTableToolbar>
      <el-table v-loading="loading" :data="list" :stripe="true" :border="true" :size="tableSize" @selection-change="handleSelectionChange">
        <el-table-column type="selection" align="center" width="50" />
        <el-table-column label="序号" type="index" width="80" align="center" />
        <el-table-column v-if="isColVisible('chineseName')" label="真菌名称" prop="chineseName" min-width="120" />
        <el-table-column v-if="isColVisible('speciesNameLatin')" label="拉丁名" prop="speciesNameLatin" min-width="150" />
        <el-table-column v-if="isColVisible('images')" label="图片信息" align="center" width="100">
          <template #default="scope">
            <div v-if="getImageCount(scope.row) > 0" class="image-info">
              <el-image
                :src="getFirstImage(scope.row)"
                style="width: 40px; height: 40px; border-radius: 4px; cursor: pointer"
                fit="cover"
                :preview-src-list="getImageList(scope.row)"
                :preview-teleported="true"
              />
              <div class="image-count" v-if="getImageCount(scope.row) > 1">
                {{ getImageCount(scope.row) }}张
              </div>
            </div>
            <span v-else style="color: #ccc; font-size: 12px">暂无图片</span>
          </template>
        </el-table-column>
        <el-table-column v-if="isColVisible('displayed')" label="是否显示" align="center" width="100">
          <template #default="scope">
            <el-switch
              v-model="scope.row.displayed"
              :active-value="true"
              :inactive-value="false"
              @change="(val) => handleStatusChange(scope.row.fungiId, val)"
            />
          </template>
        </el-table-column>
        <el-table-column v-if="isColVisible('createTime')" label="创建时间" align="center" width="160">
          <template #default="scope">
            {{ formatDate(scope.row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column v-if="isColVisible('recordTime')" label="记录时间" align="center" width="160">
          <template #default="scope">
            {{ formatDate(scope.row.recordTime || scope.row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column v-if="isColVisible('actions')" label="操作" align="center" width="140">
          <template #default="scope">
            <el-button link type="primary" @click="openForm('update', scope.row.fungiId)" v-hasPermi="['bio:fungi:update']">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(scope.row.fungiId)" v-hasPermi="['bio:fungi:delete']">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination :total="total" v-model:page="queryParams.pageNo" v-model:limit="queryParams.pageSize" @pagination="getList" />
    </ContentWrap>

    <!-- 表单弹窗 -->
    <FungiForm ref="formRef" @success="getList" />

    <!-- 导入弹窗 -->
    <FungiImport ref="importRef" @success="getList" />
    
    <!-- 批量上传图片弹窗 -->
    <BatchUploadImages ref="batchUploadRef" @success="getList" />
  </div>
</template>

<script setup lang="ts" name="Fungi">
import { ref, reactive, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

import { getFungiPage, deleteFungi, exportFungi, updateFungiDisplayStatus } from '@/api/bio/species/fungi'
import { getClassificationsByLevel, getChildClassificationsByParent } from '@/api/bio/taxonomy/classification'
import { formatDate } from '@/utils/formatTime'
import FungiForm from './FungiForm.vue'
import FungiImport from './FungiImport.vue'
import BatchUploadImages from './BatchUploadImages.vue'
import ContentWrap from '@/components/ContentWrap/src/ContentWrap.vue'
import Icon from '@/components/Icon/src/Icon.vue'
import Pagination from '@/components/Pagination/index.vue'
import SearchPanel from '@/components/ListPage/SearchPanel.vue'
import ListTableToolbar from '@/components/ListPage/ListTableToolbar.vue'

const loading = ref(true)
const list = ref<any[]>([])
const total = ref(0)
const formRef = ref()
const exportLoading = ref(false)
const queryFormRef = ref()
const multipleSelection = ref<any[]>([])
const multiple = ref(true)
const importRef = ref()
const batchUploadRef = ref()

const advanced = ref(true)

type TableSize = 'large' | 'default' | 'small'
type ColumnSetting = {
  key: string
  label: string
  visible: boolean
  disabled?: boolean
}

const tableSize = ref<TableSize>('default')
const columns = ref<ColumnSetting[]>([
  { key: 'chineseName', label: '真菌名称', visible: true, disabled: true },
  { key: 'speciesNameLatin', label: '拉丁名', visible: true },
  { key: 'images', label: '图片信息', visible: true },
  { key: 'displayed', label: '是否显示', visible: true },
  { key: 'createTime', label: '创建时间', visible: true },
  { key: 'recordTime', label: '记录时间', visible: true },
  { key: 'actions', label: '操作', visible: true, disabled: true }
])

const onColumnsUpdate = (v: ColumnSetting[]) => {
  columns.value = v
}

const isColVisible = (key: string) => {
  const col = columns.value.find((c) => c.key === key)
  return col ? col.visible : true
}

const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  chineseName: '',
  speciesNameLatin: '',
  phylumName: '',
  className: '',
  orderName: '',
  familyName: '',
  genusName: '',
  imageFirst: true,
  createTime: [] as any[]
})

// 分类筛选选项
const phylumOptions = ref<any[]>([])
const classOptions = ref<any[]>([])
const orderOptions = ref<any[]>([])
const familyOptions = ref<any[]>([])
const genusOptions = ref<any[]>([])

/** 加载门分类选项 */
const loadPhylumOptions = async () => {
  try {
    const res = await getClassificationsByLevel('phylum', '真菌分类')
    phylumOptions.value = res || []
  } catch (error) {
    console.error('加载门选项失败:', error)
  }
}

/** 监听门选择变化，加载对应的纲 */
watch(
  () => queryParams.phylumName,
  async (newVal) => {
    queryParams.className = ''
    queryParams.orderName = ''
    queryParams.familyName = ''
    queryParams.genusName = ''
    classOptions.value = []
    orderOptions.value = []
    familyOptions.value = []
    genusOptions.value = []

    if (newVal) {
      try {
        const res = await getChildClassificationsByParent('phylum', newVal, '真菌分类')
        classOptions.value = res || []
      } catch (error) {
        console.error('加载纲选项失败:', error)
      }
    }
  }
)

/** 监听纲选择变化，加载对应的目 */
watch(
  () => queryParams.className,
  async (newVal) => {
    queryParams.orderName = ''
    queryParams.familyName = ''
    queryParams.genusName = ''
    orderOptions.value = []
    familyOptions.value = []
    genusOptions.value = []

    if (newVal) {
      try {
        const res = await getChildClassificationsByParent('class', newVal, '真菌分类')
        orderOptions.value = res || []
      } catch (error) {
        console.error('加载目选项失败:', error)
      }
    }
  }
)

/** 监听目选择变化，加载对应的科 */
watch(
  () => queryParams.orderName,
  async (newVal) => {
    queryParams.familyName = ''
    queryParams.genusName = ''
    familyOptions.value = []
    genusOptions.value = []

    if (newVal) {
      try {
        const res = await getChildClassificationsByParent('order', newVal, '真菌分类')
        familyOptions.value = res || []
      } catch (error) {
        console.error('加载科选项失败:', error)
      }
    }
  }
)

/** 监听科选择变化，加载对应的属 */
watch(
  () => queryParams.familyName,
  async (newVal) => {
    queryParams.genusName = ''
    genusOptions.value = []

    if (newVal) {
      try {
        const res = await getChildClassificationsByParent('family', newVal, '真菌分类')
        genusOptions.value = res || []
      } catch (error) {
        console.error('加载属选项失败:', error)
      }
    }
  }
)

/** 查询真菌列表 */
const getList = async () => {
  loading.value = true
  try {
    const response = await getFungiPage(queryParams)
    if (response && response.list) {
      list.value = response.list || []
      total.value = response.total || 0
    } else {
      list.value = []
      total.value = 0
      ElMessage.error('获取真菌列表失败：响应格式错误')
    }
  } catch (error: any) {
    console.error('查询真菌列表失败:', error)
    list.value = []
    total.value = 0
    ElMessage.error('获取真菌列表失败：' + (error.message || error))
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

/** 多选框选中数据 */
const handleSelectionChange = (selection: any[]) => {
  multipleSelection.value = selection
  multiple.value = !selection.length
}

/** 打开表单 */
const openForm = (type: string, id?: number) => {
  formRef.value?.open(type, id)
}

/** 删除按钮操作 */
const handleDelete = (id?: number, batch?: boolean) => {
  const ids = id ? [id] : multipleSelection.value.map((item: any) => item.fungiId)
  if (!ids.length) {
    ElMessage.warning('请至少选择一条记录')
    return
  }

  ElMessageBox.confirm('确认要删除选中的数据吗？', '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      if (id) {
        await deleteFungi(id)
      } else {
        for (const itemId of ids) {
          await deleteFungi(itemId)
        }
      }
      ElMessage.success('删除成功')
      getList()
    } catch (error) {
      ElMessage.error('删除失败')
    }
  }).catch(() => {})
}

/** 导出按钮操作 */
const handleExport = async () => {
  exportLoading.value = true
  try {
    const response = await exportFungi(queryParams)
    if (response instanceof Blob) {
      const url = window.URL.createObjectURL(response)
      const link = document.createElement('a')
      link.href = url
      link.download = '真菌信息.xlsx'
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      window.URL.revokeObjectURL(url)
      ElMessage.success('导出成功')
    } else {
      ElMessage.warning('导出返回的不是文件流')
    }
  } catch (error: any) {
    console.error('导出失败:', error)
    ElMessage.error('导出失败：' + (error.message || '未知错误'))
  } finally {
    exportLoading.value = false
  }
}

const handleImport = () => {
  importRef.value?.open()
}

/** 批量上传图片 */
const handleBatchUploadImages = () => {
  batchUploadRef.value?.open()
}

/** 解析图片URL字符串为数组 */
const parseImageUrls = (urlString: string): string[] => {
  if (!urlString) return []
  return urlString
    .split(',')
    .filter((url) => url && url.trim())
    .map((url) => {
      const trimmedUrl = url.trim()
      if (trimmedUrl && !trimmedUrl.startsWith('http') && !trimmedUrl.startsWith('/')) {
        return `/admin-api/infra/file/${trimmedUrl}`
      }
      return trimmedUrl
    })
}

/** 获取真菌的所有图片列表 */
const getImageList = (fungi: any): string[] => {
  const images: string[] = []
  images.push(...parseImageUrls(fungi.fungiImageUrl || ''))
  return images
}

/** 获取图片数量 */
const getImageCount = (fungi: any): number => getImageList(fungi).length

/** 获取第一张图片 */
const getFirstImage = (fungi: any): string => {
  const images = getImageList(fungi)
  return images.length > 0 ? images[0] : ''
}

/** 修改真菌显示状态 */
const handleStatusChange = async (id: number, status: boolean) => {
  try {
    await updateFungiDisplayStatus(id, status)
    ElMessage.success('修改成功')
    getList()
  } catch (error) {
    ElMessage.error('修改失败')
    getList()
  }
}

onMounted(() => {
  getList()
  loadPhylumOptions()
})
</script>

<style scoped>
.page-header {
  margin-bottom: 20px;
  padding: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 8px;
  color: #ffffff;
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

.nowrap-form-labels :deep(.el-form-item__label) {
  white-space: nowrap;
}

/* 图片信息样式（与植物一致） */
.image-info {
  position: relative;
  display: inline-block;
}

.image-count {
  position: absolute;
  bottom: -2px;
  right: -2px;
  background: #409eff;
  color: white;
  font-size: 10px;
  padding: 1px 4px;
  border-radius: 8px;
  line-height: 1.2;
  min-width: 16px;
  text-align: center;
}
</style>
