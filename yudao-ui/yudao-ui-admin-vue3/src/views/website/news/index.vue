<template>
  <div>
    <SearchPanel :show-advanced-toggle="false">
      <template #default>
        <el-form
          ref="queryFormRef"
          :inline="true"
          :model="queryParams"
          label-width="68px"
          class="nowrap-form-labels"
        >
          <el-form-item label="标题" prop="title">
            <el-input
              v-model="queryParams.title"
              class="!w-240px"
              clearable
              placeholder="请输入新闻标题"
              @keyup.enter="handleQuery"
            />
          </el-form-item>
          <el-form-item label="状态" prop="status">
            <el-select v-model="queryParams.status" class="!w-240px" clearable placeholder="请选择状态">
              <el-option label="草稿" :value="0" />
              <el-option label="已发布" :value="1" />
              <el-option label="已下架" :value="2" />
            </el-select>
          </el-form-item>
          <el-form-item label="分类" prop="category">
            <el-select v-model="queryParams.category" class="!w-240px" clearable placeholder="请选择分类">
              <el-option label="保护动态" value="保护动态" />
              <el-option label="科研进展" value="科研进展" />
              <el-option label="政策法规" value="政策法规" />
              <el-option label="公告通知" value="公告通知" />
              <el-option label="活动资讯" value="活动资讯" />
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
              class="!w-240px"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleQuery">
              <Icon class="mr-5px" icon="ep:search" />
              搜索
            </el-button>
            <el-button @click="resetQuery">
              <Icon class="mr-5px" icon="ep:refresh" />
              重置
            </el-button>
          </el-form-item>
        </el-form>
      </template>
    </SearchPanel>

    <ContentWrap>
      <ListTableToolbar title="新闻列表" :total="total" v-model="tableSize" @refresh="getList">
        <template #actions>
          <el-button type="primary" @click="openForm('create')" v-hasPermi="['portal:news:create']">
            <Icon class="mr-5px" icon="ep:plus" />
            新增
          </el-button>
        </template>
      </ListTableToolbar>

      <el-table
        v-loading="loading"
        :data="list"
        :stripe="true"
        :border="true"
        :size="tableSize"
      >
      <el-table-column align="center" label="ID" prop="id" width="80" />
      <el-table-column align="center" label="标题" prop="title" min-width="200" show-overflow-tooltip />
      <el-table-column align="center" label="分类" prop="category" width="100">
        <template #default="scope">
          <el-tag v-if="scope.row.category">{{ scope.row.category }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column align="center" label="状态" prop="status" width="100">
        <template #default="scope">
          <el-tag v-if="scope.row.status === 0" type="info">草稿</el-tag>
          <el-tag v-else-if="scope.row.status === 1" type="success">已发布</el-tag>
          <el-tag v-else-if="scope.row.status === 2" type="warning">已下架</el-tag>
        </template>
      </el-table-column>
      <el-table-column align="center" label="作者" prop="author" width="100" />
      <el-table-column
        align="center"
        label="发布日期"
        prop="publishDate"
        width="180"
        :formatter="dateFormatter"
      />
      <el-table-column align="center" label="浏览量" prop="viewCount" width="80" />
      <el-table-column
        align="center"
        label="创建时间"
        prop="createTime"
        width="180"
        :formatter="dateFormatter"
      />
      <el-table-column align="center" fixed="right" label="操作" width="200">
        <template #default="scope">
          <el-button
            v-hasPermi="['portal:news:update']"
            link
            type="primary"
            @click="openForm('update', scope.row.id)"
          >
            编辑
          </el-button>
          <el-button
            v-if="scope.row.status === 0"
            v-hasPermi="['portal:news:update']"
            link
            type="success"
            @click="handlePublish(scope.row)"
          >
            发布
          </el-button>
          <el-button
            v-if="scope.row.status === 1"
            v-hasPermi="['portal:news:update']"
            link
            type="warning"
            @click="handleUpdateStatus(scope.row, 2)"
          >
            下架
          </el-button>
          <el-button
            v-if="scope.row.status === 2"
            v-hasPermi="['portal:news:update']"
            link
            type="success"
            @click="handleUpdateStatus(scope.row, 1)"
          >
            重新发布
          </el-button>
          <el-button
            v-hasPermi="['portal:news:delete']"
            link
            type="danger"
            @click="handleDelete(scope.row.id)"
          >
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <!-- 分页 -->
    <Pagination
      v-model:limit="queryParams.pageSize"
      v-model:page="queryParams.pageNo"
      :total="total"
      @pagination="getList"
    />
    </ContentWrap>

    <!-- 表单弹窗：添加/修改 -->
    <NewsForm ref="formRef" @success="getList" />
  </div>
</template>

<script lang="ts" setup>
import { dateFormatter } from '@/utils/formatTime'
import { getNewsPage, deleteNews, publishNews, updateNewsStatus } from '@/api/website/news'
import NewsForm from './NewsForm.vue'
import SearchPanel from '@/components/ListPage/SearchPanel.vue'
import ListTableToolbar from '@/components/ListPage/ListTableToolbar.vue'

defineOptions({ name: 'WebsiteNews' })

const message = useMessage() // 消息弹窗
const { t } = useI18n() // 国际化

const loading = ref(true) // 列表的加载中
const total = ref(0) // 列表的总页数
const list = ref([]) // 列表的数据
const tableSize = ref<'large' | 'default' | 'small'>('default')
const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  title: undefined,
  status: undefined,
  category: undefined,
  createTime: []
})
const queryFormRef = ref() // 搜索的表单

/** 查询列表 */
const getList = async () => {
  loading.value = true
  try {
    const data = await getNewsPage(queryParams)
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
    await deleteNews(id)
    message.success(t('common.delSuccess'))
    // 刷新列表
    await getList()
  } catch {}
}

/** 发布按钮操作 */
const handlePublish = async (row: any) => {
  try {
    await message.confirm('确认要发布该新闻吗？')
    await publishNews(row.id)
    message.success('发布成功')
    await getList()
  } catch {}
}

/** 更新状态 */
const handleUpdateStatus = async (row: any, status: number) => {
  try {
    const statusText = status === 2 ? '下架' : status === 1 ? '重新发布' : '发布'
    await message.confirm(`确认要${statusText}该新闻吗？`)
    await updateNewsStatus(row.id, status)
    message.success(`${statusText}成功`)
    await getList()
  } catch {}
}

/** 初始化 **/
onMounted(() => {
  getList()
})
</script>

<style scoped>
.nowrap-form-labels :deep(.el-form-item__label) {
  white-space: nowrap;
}
</style>
